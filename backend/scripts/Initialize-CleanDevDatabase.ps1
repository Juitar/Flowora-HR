[CmdletBinding()]
param(
    [switch]$Execute,
    [string]$ConfirmDatabaseName,
    [string]$EmployeeNo,
    [string]$EmployeeName,
    [string]$EmployeeEmail,
    [string]$EmployeeMobile,
    [datetime]$EmployeeHireDate,
    [securestring]$EmployeePassword,
    [string]$EnvFile = (Join-Path $PSScriptRoot '..\.env')
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$DatabaseName = 'flowora_hr_dev_clean'
$BaselineVersion = '20260718000700'
$BaselineFileName = "B${BaselineVersion}__flowora_hr_clean_baseline.sql"
$BackendRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$RepositoryRoot = (Resolve-Path (Join-Path $BackendRoot '..')).Path
$MigrationDirectory = Join-Path $BackendRoot 'src\main\resources\db\migration'
$BaselineFile = Join-Path $MigrationDirectory $BaselineFileName

$Ids = @{
    User = [long]499000000000000001
    Employee = [long]499000000000000101
    OrganizationNode = [long]499000000000000201
    OrganizationRelation = [long]499000000000000301
    UserRole = [long]499000000000000401
    EmployeeNumberSequence = [long]499000000000000501
}

function Read-EnvFile {
    param([string]$Path)

    if (-not (Test-Path -LiteralPath $Path)) {
        throw "Environment file was not found: $Path"
    }
    $result = @{}
    foreach ($line in Get-Content -LiteralPath $Path) {
        if ($line -notmatch '^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.*)$') {
            continue
        }
        $key = $Matches[1]
        $value = $Matches[2].Trim()
        if ($value.Length -ge 2 -and (($value.StartsWith('"') -and $value.EndsWith('"')) -or
                ($value.StartsWith("'") -and $value.EndsWith("'")))) {
            $value = $value.Substring(1, $value.Length - 2)
        }
        $result[$key] = $value
    }
    return $result
}

function Require-EnvValue {
    param([hashtable]$Values, [string]$Key)

    if (-not $Values.ContainsKey($Key) -or [string]::IsNullOrWhiteSpace($Values[$Key])) {
        throw "Required environment key is missing: $Key"
    }
    return [string]$Values[$Key]
}

function Get-CleanJdbcUrl {
    param([string]$JdbcUrl)

    if ($JdbcUrl -notmatch '^(jdbc:mysql://)([^/]+)/([^?;]+)(.*)$') {
        throw 'DB_URL must be a MySQL JDBC URL with an explicit database name.'
    }
    $protocol = $Matches[1]
    $authority = $Matches[2]
    $suffix = $Matches[4]
    if ($suffix -match '(?i)(SPRING_FLYWAY_TARGET|flyway\.target)') {
        throw 'Flyway target must not be embedded in DB_URL.'
    }
    return "$protocol$authority/$DatabaseName$suffix"
}

function Get-MySqlEndpoint {
    param([string]$JdbcUrl)

    if ($JdbcUrl -notmatch '^jdbc:mysql://([^/:?#]+)(?::([0-9]+))?/') {
        throw 'Unable to parse the MySQL host and port from DB_URL.'
    }
    return @{
        Host = $Matches[1]
        Port = if ($Matches[2]) { $Matches[2] } else { '3306' }
    }
}

function Invoke-MySql {
    param(
        [string]$Sql,
        [string]$HostName,
        [string]$Port,
        [string]$User,
        [string]$Password,
        [switch]$Sensitive
    )

    $mysql = Get-Command mysql -ErrorAction SilentlyContinue
    if (-not $mysql) {
        throw 'mysql client was not found on PATH.'
    }
    $previousPassword = $env:MYSQL_PWD
    try {
        $env:MYSQL_PWD = $Password
        $arguments = @(
            '--protocol=tcp',
            "--host=$HostName",
            "--port=$Port",
            "--user=$User",
            '--default-character-set=utf8mb4',
            '--batch',
            '--skip-column-names'
        )
        $output = $Sql | & $mysql.Source @arguments 2>&1
        if ($LASTEXITCODE -ne 0) {
            if ($Sensitive) {
                throw 'A sensitive MySQL operation failed; output was suppressed.'
            }
            throw "MySQL operation failed: $($output -join [Environment]::NewLine)"
        }
        return @($output)
    }
    finally {
        if ($null -eq $previousPassword) {
            Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
        }
        else {
            $env:MYSQL_PWD = $previousPassword
        }
    }
}

function ConvertTo-SqlString {
    param([string]$Value)

    return "'" + $Value.Replace("'", "''") + "'"
}

function Get-BcryptHash {
    param([securestring]$Password, [string]$JavaHome)

    $java = Join-Path $JavaHome 'bin\java.exe'
    if (-not (Test-Path -LiteralPath $java)) {
        throw 'JAVA_HOME must point to a JDK 21 installation.'
    }

    $tempDirectory = Join-Path ([IO.Path]::GetTempPath()) ("flowora-clean-" + [guid]::NewGuid())
    New-Item -ItemType Directory -Path $tempDirectory | Out-Null
    try {
        $classpathFile = Join-Path $tempDirectory 'classpath.txt'
        $sourceFile = Join-Path $tempDirectory 'FloworaBcrypt.java'
        $source = @'
import java.io.BufferedReader;
import java.io.InputStreamReader;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class FloworaBcrypt {
    public static void main(String[] args) throws Exception {
        String value = new BufferedReader(new InputStreamReader(System.in)).readLine();
        if (value == null) throw new IllegalArgumentException("password is required");
        System.out.print(new BCryptPasswordEncoder().encode(value));
    }
}
'@
        [IO.File]::WriteAllText($sourceFile, $source, [Text.UTF8Encoding]::new($false))

        $previousJavaHome = $env:JAVA_HOME
        try {
            $env:JAVA_HOME = $JavaHome
            $mavenArguments = @(
                '-q',
                '-f',
                (Join-Path $BackendRoot 'pom.xml'),
                'dependency:build-classpath',
                "-Dmdep.outputFile=$classpathFile"
            )
            & mvn.cmd @mavenArguments | Out-Null
            if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath $classpathFile)) {
                throw 'Unable to build the backend dependency classpath.'
            }
        }
        finally {
            $env:JAVA_HOME = $previousJavaHome
        }

        $plainText = $null
        $pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($Password)
        try {
            $plainText = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer)
            if ($plainText.Length -lt 8 -or $plainText.Length -gt 128 -or
                    $plainText -notmatch '[a-z]' -or $plainText -notmatch '[A-Z]' -or
                    $plainText -notmatch '[0-9]') {
                throw 'Initial employee password does not satisfy the application password policy.'
            }
            $classpath = Get-Content -Raw -LiteralPath $classpathFile
            $hash = $plainText | & $java --class-path $classpath $sourceFile
            if ($LASTEXITCODE -ne 0 -or $hash -notmatch '^\$2[aby]\$[0-9]{2}\$[./A-Za-z0-9]{53}$') {
                throw 'BCrypt generation failed.'
            }
            return [string]$hash
        }
        finally {
            if ($null -ne $plainText) { $plainText = $null }
            [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer)
        }
    }
    finally {
        Remove-Item -LiteralPath $tempDirectory -Recurse -Force -ErrorAction SilentlyContinue
    }
}

function Invoke-FlywayGoal {
    param([string]$Goal, [string]$JdbcUrl, [string]$User, [string]$Password, [string]$JavaHome)

    $oldValues = @{
        JAVA_HOME = $env:JAVA_HOME
        FLYWAY_URL = $env:FLYWAY_URL
        FLYWAY_USER = $env:FLYWAY_USER
        FLYWAY_PASSWORD = $env:FLYWAY_PASSWORD
        FLYWAY_TARGET = $env:FLYWAY_TARGET
        FLYWAY_LOCATIONS = $env:FLYWAY_LOCATIONS
        FLYWAY_CLEAN_DISABLED = $env:FLYWAY_CLEAN_DISABLED
    }
    try {
        $env:JAVA_HOME = $JavaHome
        $env:FLYWAY_URL = $JdbcUrl
        $env:FLYWAY_USER = $User
        $env:FLYWAY_PASSWORD = $Password
        $env:FLYWAY_TARGET = $BaselineVersion
        $env:FLYWAY_LOCATIONS = 'filesystem:' + $MigrationDirectory.Replace('\', '/')
        $env:FLYWAY_CLEAN_DISABLED = 'true'
        & mvn.cmd -f (Join-Path $BackendRoot 'pom.xml') "org.flywaydb:flyway-maven-plugin:11.7.2:$Goal"
        if ($LASTEXITCODE -ne 0) {
            throw "Flyway $Goal failed."
        }
    }
    finally {
        foreach ($entry in $oldValues.GetEnumerator()) {
            if ($null -eq $entry.Value) {
                Remove-Item "Env:$($entry.Key)" -ErrorAction SilentlyContinue
            }
            else {
                Set-Item "Env:$($entry.Key)" $entry.Value
            }
        }
    }
}

function Update-LocalDatabaseEnvironment {
    param([string]$Path, [string]$JdbcUrl)

    $content = Get-Content -Raw -LiteralPath $Path
    if ($content -notmatch '(?m)^DB_URL=') {
        throw 'DB_URL is missing from the environment file.'
    }
    $content = [regex]::Replace($content, '(?m)^DB_URL=.*$', "DB_URL=$JdbcUrl")
    if ($content -match '(?m)^SPRING_FLYWAY_TARGET=') {
        $content = [regex]::Replace(
            $content,
            '(?m)^SPRING_FLYWAY_TARGET=.*$',
            "SPRING_FLYWAY_TARGET=$BaselineVersion"
        )
    }
    else {
        $content = $content.TrimEnd() + [Environment]::NewLine + "SPRING_FLYWAY_TARGET=$BaselineVersion" + [Environment]::NewLine
    }
    [IO.File]::WriteAllText((Resolve-Path -LiteralPath $Path), $content, [Text.UTF8Encoding]::new($false))
}

if (-not (Test-Path -LiteralPath $BaselineFile)) {
    throw "Clean baseline candidate was not found: $BaselineFileName"
}
$auditScript = Join-Path $PSScriptRoot 'audit_clean_baseline.py'
if (-not (Test-Path -LiteralPath $auditScript)) {
    throw 'Clean baseline audit script was not found.'
}
& python $auditScript
if ($LASTEXITCODE -ne 0) {
    throw 'Clean baseline static audit failed.'
}

$environment = Read-EnvFile -Path $EnvFile
$currentUrl = Require-EnvValue -Values $environment -Key 'DB_URL'
$databaseUser = Require-EnvValue -Values $environment -Key 'DB_USERNAME'
$databasePassword = Require-EnvValue -Values $environment -Key 'DB_PASSWORD'
$javaHome = Require-EnvValue -Values $environment -Key 'JAVA_HOME'
$cleanUrl = Get-CleanJdbcUrl -JdbcUrl $currentUrl
$endpoint = Get-MySqlEndpoint -JdbcUrl $currentUrl

Write-Host "Mode: $($(if ($Execute) { 'EXECUTE' } else { 'AUDIT ONLY' }))"
Write-Host "Target database: $DatabaseName"
Write-Host "Baseline: $BaselineFileName"
Write-Host 'Secrets: loaded but not displayed'

if (-not $Execute) {
    Write-Host 'No database operation was performed. Use -Execute with the exact confirmation name after approval.'
    exit 0
}

if ($ConfirmDatabaseName -cne $DatabaseName) {
    throw "-ConfirmDatabaseName must exactly equal $DatabaseName"
}
if ($EmployeeNo -notmatch '^(?<year>[0-9]{4})01(?<sequence>[0-9]{3})$') {
    throw 'EmployeeNo must use the clean bootstrap format YYYY01NNN.'
}
$employeeYear = [int]$Matches['year']
$employeeSequence = [int]$Matches['sequence']
if ($EmployeeHireDate -eq [datetime]::MinValue -or $EmployeeHireDate.Year -ne $employeeYear) {
    throw 'EmployeeHireDate year must match EmployeeNo.'
}
if ([string]::IsNullOrWhiteSpace($EmployeeName) -or $EmployeeName.Length -gt 32) {
    throw 'EmployeeName must contain 1-32 characters.'
}
if ($EmployeeEmail -notmatch '^[^\s@]+@[^\s@]+\.[^\s@]+$' -or $EmployeeEmail.Length -gt 128) {
    throw 'EmployeeEmail is invalid.'
}
if ($EmployeeMobile -notmatch '^\+?[0-9-]{6,20}$') {
    throw 'EmployeeMobile is invalid.'
}

$securePassword = if ($null -ne $EmployeePassword) {
    $EmployeePassword
}
else {
    Read-Host 'Initial employee password' -AsSecureString
}
$passwordHash = Get-BcryptHash -Password $securePassword -JavaHome $javaHome

$mysqlConnection = @{
    HostName = $endpoint.Host
    Port = $endpoint.Port
    User = $databaseUser
    Password = $databasePassword
}

$databaseExistsSql = "SELECT COUNT(*) FROM information_schema.schemata WHERE schema_name = '$DatabaseName';"
$databaseExists = [int](Invoke-MySql -Sql $databaseExistsSql @mysqlConnection | Select-Object -First 1)
if ($databaseExists -eq 0) {
    $hasAdminUser = $environment.ContainsKey('DB_ADMIN_USERNAME') -and
        -not [string]::IsNullOrWhiteSpace($environment['DB_ADMIN_USERNAME'])
    $hasAdminPassword = $environment.ContainsKey('DB_ADMIN_PASSWORD') -and
        -not [string]::IsNullOrWhiteSpace($environment['DB_ADMIN_PASSWORD'])
    if (-not ($hasAdminUser -and $hasAdminPassword)) {
        throw 'The application database account cannot create the clean schema. Add local DB_ADMIN_USERNAME and DB_ADMIN_PASSWORD, or have an administrator create and grant only flowora_hr_dev_clean.'
    }
    if ($databaseUser -notmatch '^[A-Za-z0-9_]+$') {
        throw 'DB_USERNAME cannot be represented safely in the scoped GRANT statement.'
    }

    $currentAccount = [string](Invoke-MySql -Sql 'SELECT CURRENT_USER();' @mysqlConnection | Select-Object -First 1)
    if ($currentAccount -notmatch '^([^@]+)@(.+)$' -or $Matches[1] -cne $databaseUser) {
        throw 'Unable to determine the application database account host scope.'
    }
    $databaseAccountHost = $Matches[2].Replace("'", "''")
    $adminConnection = @{
        HostName = $endpoint.Host
        Port = $endpoint.Port
        User = [string]$environment['DB_ADMIN_USERNAME']
        Password = [string]$environment['DB_ADMIN_PASSWORD']
    }
    $createDatabaseSql = @"
CREATE DATABASE ``$DatabaseName`` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
GRANT ALL PRIVILEGES ON ``$DatabaseName``.* TO '$databaseUser'@'$databaseAccountHost';
"@
    Invoke-MySql -Sql $createDatabaseSql @adminConnection -Sensitive | Out-Null
}

$tableCountSql = "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = '$DatabaseName';"
$tableCount = [int](Invoke-MySql -Sql $tableCountSql @mysqlConnection | Select-Object -First 1)
if ($tableCount -ne 0) {
    throw "Target database is not empty (table count: $tableCount). No migration was run."
}

foreach ($goal in @('info', 'migrate', 'validate', 'info')) {
    Invoke-FlywayGoal -Goal $goal -JdbcUrl $cleanUrl -User $databaseUser -Password $databasePassword -JavaHome $javaHome
}

$reservedIdSql = @"
USE ``$DatabaseName``;
SELECT
    (SELECT COUNT(*) FROM employee WHERE id = $($Ids.Employee) OR employee_no = $(ConvertTo-SqlString $EmployeeNo)) +
    (SELECT COUNT(*) FROM employee_personal_info WHERE id = $($Ids.Employee)) +
    (SELECT COUNT(*) FROM employee_work_info WHERE id = $($Ids.Employee)) +
    (SELECT COUNT(*) FROM organization_node WHERE id = $($Ids.OrganizationNode)) +
    (SELECT COUNT(*) FROM organization_node_relation WHERE id = $($Ids.OrganizationRelation)) +
    (SELECT COUNT(*) FROM sys_user WHERE id = $($Ids.User) OR employee_no = $(ConvertTo-SqlString $EmployeeNo)) +
    (SELECT COUNT(*) FROM sys_user_role WHERE id = $($Ids.UserRole)) +
    (SELECT COUNT(*) FROM employee_no_sequence WHERE id = $($Ids.EmployeeNumberSequence));
"@
$reservedCount = [int](Invoke-MySql -Sql $reservedIdSql @mysqlConnection -Sensitive | Select-Object -First 1)
if ($reservedCount -ne 0) {
    throw 'A reserved bootstrap id or employee number is already occupied.'
}

$referenceSql = @"
USE ``$DatabaseName``;
SELECT
    (SELECT COUNT(*) FROM department WHERE id = 310000000000000001 AND code = '01' AND is_deleted = 0) +
    (SELECT COUNT(*) FROM position WHERE id = 313000000000000002 AND is_deleted = 0) +
    (SELECT COUNT(*) FROM organization_node WHERE id = 311000000000000001 AND node_type = 'DEPARTMENT' AND is_deleted = 0) +
    (SELECT COUNT(*) FROM sys_role WHERE id = 320000000000000006 AND role_code = 'EMPLOYEE' AND is_deleted = 0);
"@
$referenceCount = [int](Invoke-MySql -Sql $referenceSql @mysqlConnection | Select-Object -First 1)
if ($referenceCount -ne 4) {
    throw 'Required organization or EMPLOYEE role seed data is missing.'
}

$employeeNoSql = ConvertTo-SqlString $EmployeeNo
$employeeNameSql = ConvertTo-SqlString $EmployeeName
$employeeEmailSql = ConvertTo-SqlString $EmployeeEmail
$employeeMobileSql = ConvertTo-SqlString $EmployeeMobile
$hireDateSql = ConvertTo-SqlString $EmployeeHireDate.ToString('yyyy-MM-dd')
$passwordHashSql = ConvertTo-SqlString $passwordHash
$sequence = $employeeSequence
$employeeSql = @"
USE ``$DatabaseName``;
START TRANSACTION;
INSERT INTO employee
    (id, employee_no, user_id, account_status, status, hire_date, hire_type, version,
     is_deleted, creator_id, updater_id)
VALUES
    ($($Ids.Employee), $employeeNoSql, NULL, 'ACTIVE', 2, $hireDateSql, 1, 0, 0, 0, 0);
INSERT INTO employee_personal_info
    (id, employee_id, name, gender, phone, email, id_card, is_deleted, creator_id, updater_id)
VALUES
    ($($Ids.Employee), $($Ids.Employee), $employeeNameSql, 0, $employeeMobileSql,
     $employeeEmailSql, '', 0, 0, 0);
INSERT INTO employee_work_info
    (id, employee_id, department_id, position_id, job_level, effective_start_date,
     version, is_deleted, creator_id, updater_id)
VALUES
    ($($Ids.Employee), $($Ids.Employee), 310000000000000001, 313000000000000002,
     'P1', $hireDateSql, 0, 0, 0, 0);
INSERT INTO organization_node
    (id, node_type, business_id, status, version, is_deleted, creator_id, updater_id)
VALUES
    ($($Ids.OrganizationNode), 'EMPLOYEE', $($Ids.Employee), 'ACTIVE', 0, 0, 0, 0);
INSERT INTO organization_node_relation
    (id, parent_node_id, child_node_id, relation_type, sort_order, node_level,
     department_level, node_path, effective_start_time, current_flag, version,
     creator_id, updater_id)
VALUES
    ($($Ids.OrganizationRelation), 311000000000000001, $($Ids.OrganizationNode),
     'PRIMARY', 10, 2, NULL,
     '/311000000000000001/$($Ids.OrganizationNode)/', CONCAT($hireDateSql, ' 00:00:00'),
     1, 0, 0, 0);
INSERT INTO sys_user
    (id, employee_no, password_hash, real_name, employee_id, email, mobile, status,
     first_login, failed_login_count, token_version, password_update_time,
     is_deleted, creator_id, updater_id)
VALUES
    ($($Ids.User), $employeeNoSql, $passwordHashSql, $employeeNameSql, $($Ids.Employee),
     $employeeEmailSql, $employeeMobileSql, 'ACTIVE', 0, 0, 1, CURRENT_TIMESTAMP, 0, 0, 0);
UPDATE employee SET user_id = $($Ids.User) WHERE id = $($Ids.Employee);
INSERT INTO sys_user_role
    (id, user_id, role_id, is_deleted, creator_id, updater_id)
VALUES
    ($($Ids.UserRole), $($Ids.User), 320000000000000006, 0, 0, 0);
INSERT INTO employee_no_sequence
    (id, year, dept_code, current_seq, version)
VALUES
    ($($Ids.EmployeeNumberSequence), $($EmployeeHireDate.Year), '01', $sequence, 0);
COMMIT;
"@

Invoke-MySql -Sql $employeeSql @mysqlConnection -Sensitive | Out-Null

Update-LocalDatabaseEnvironment -Path $EnvFile -JdbcUrl $cleanUrl
Write-Host 'Clean database migration and employee bootstrap completed.'
Write-Host 'The local DB_URL and SPRING_FLYWAY_TARGET values were updated without displaying secrets.'
