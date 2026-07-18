[CmdletBinding()]
param(
    [switch]$Execute,
    [string]$ConfirmDatabaseName,
    [securestring]$InitialPassword,
    [string]$EnvFile = (Join-Path $PSScriptRoot '..\.env')
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$DatabaseName = 'flowora_hr_dev_clean'
$BaselineVersion = '20260718000700'
$BackendRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path

# The existing bootstrap employee owns ...001/101/201/301/401. These IDs are a
# separate reserved segment for the four role fixtures.
$Fixtures = @(
    [pscustomobject]@{
        Label = 'CEO'; RoleCode = 'CEO'; EmployeeNo = '202601002'; Name = 'Integration CEO'
        Email = 'ceo.integration@flowora.test'; Mobile = '13800002002'; DepartmentId = [long]310000000000000001
        DepartmentNodeId = [long]311000000000000001; PositionId = [long]313000000000000001
        UserId = [long]499000000000000002; EmployeeId = [long]499000000000000102
        OrganizationNodeId = [long]499000000000000202; RelationId = [long]499000000000000302
        UserRoleId = [long]499000000000000402; SequenceId = $null; DepartmentCode = '01'
        ExpectedSequence = 1; NextSequence = 2; AssignDepartmentManager = $false
    },
    [pscustomobject]@{
        Label = 'Department Manager'; RoleCode = 'DEPARTMENT_MANAGER'; EmployeeNo = '202602001'; Name = 'Integration Manager'
        Email = 'manager.integration@flowora.test'; Mobile = '13800002003'; DepartmentId = [long]310000000000000002
        DepartmentNodeId = [long]311000000000000002; PositionId = [long]313000000000000001
        UserId = [long]499000000000000003; EmployeeId = [long]499000000000000103
        OrganizationNodeId = [long]499000000000000203; RelationId = [long]499000000000000303
        UserRoleId = [long]499000000000000403; SequenceId = [long]499000000000000503; DepartmentCode = '02'
        ExpectedSequence = 0; NextSequence = 1; AssignDepartmentManager = $true
    },
    [pscustomobject]@{
        Label = 'HR Specialist'; RoleCode = 'HR_SPECIALIST'; EmployeeNo = '202605001'; Name = 'Integration HR'
        Email = 'hr.integration@flowora.test'; Mobile = '13800002004'; DepartmentId = [long]310000000000000005
        DepartmentNodeId = [long]311000000000000005; PositionId = [long]313000000000000003
        UserId = [long]499000000000000004; EmployeeId = [long]499000000000000104
        OrganizationNodeId = [long]499000000000000204; RelationId = [long]499000000000000304
        UserRoleId = [long]499000000000000404; SequenceId = [long]499000000000000504; DepartmentCode = '05'
        ExpectedSequence = 0; NextSequence = 1; AssignDepartmentManager = $false
    },
    [pscustomobject]@{
        Label = 'Finance Specialist'; RoleCode = 'FINANCE_SPECIALIST'; EmployeeNo = '202606001'; Name = 'Integration Finance'
        Email = 'finance.integration@flowora.test'; Mobile = '13800002005'; DepartmentId = [long]310000000000000006
        DepartmentNodeId = [long]311000000000000006; PositionId = [long]313000000000000002
        UserId = [long]499000000000000005; EmployeeId = [long]499000000000000105
        OrganizationNodeId = [long]499000000000000205; RelationId = [long]499000000000000305
        UserRoleId = [long]499000000000000405; SequenceId = [long]499000000000000505; DepartmentCode = '06'
        ExpectedSequence = 0; NextSequence = 1; AssignDepartmentManager = $false
    }
)

function Read-EnvFile {
    param([string]$Path)

    if (-not (Test-Path -LiteralPath $Path)) {
        throw "Environment file was not found: $Path"
    }
    $result = @{}
    foreach ($line in Get-Content -LiteralPath $Path) {
        if ($line -notmatch '^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.*)$') { continue }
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

function Get-MySqlEndpoint {
    param([string]$JdbcUrl)

    if ($JdbcUrl -notmatch '^jdbc:mysql://([^/:?#]+)(?::([0-9]+))?/([^?;]+)(.*)$') {
        throw 'DB_URL must be a MySQL JDBC URL with an explicit database name.'
    }
    if ($Matches[3] -cne $DatabaseName) {
        throw "DB_URL must point only to $DatabaseName."
    }
    if ($Matches[4] -match '(?i)(SPRING_FLYWAY_TARGET|flyway\.target)') {
        throw 'Flyway target must not be embedded in DB_URL.'
    }
    return @{ Host = $Matches[1]; Port = if ($Matches[2]) { $Matches[2] } else { '3306' } }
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
    if (-not $mysql) { throw 'mysql client was not found on PATH.' }
    $previousPassword = $env:MYSQL_PWD
    try {
        $env:MYSQL_PWD = $Password
        $arguments = @(
            '--protocol=tcp',
            "--host=$HostName",
            "--port=$Port",
            "--user=$User",
            "--database=$DatabaseName",
            '--default-character-set=utf8mb4',
            '--batch',
            '--skip-column-names'
        )
        $output = $Sql | & $mysql.Source @arguments 2>&1
        if ($LASTEXITCODE -ne 0) {
            if ($Sensitive) { throw 'A sensitive MySQL operation failed; output was suppressed.' }
            throw "MySQL operation failed: $($output -join [Environment]::NewLine)"
        }
        return @($output)
    }
    finally {
        if ($null -eq $previousPassword) { Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue }
        else { $env:MYSQL_PWD = $previousPassword }
    }
}

function ConvertTo-SqlString {
    param([string]$Value)
    return "'" + $Value.Replace("'", "''") + "'"
}

function Get-BcryptHash {
    param([securestring]$Password, [string]$JavaHome)

    $java = Join-Path $JavaHome 'bin\java.exe'
    if (-not (Test-Path -LiteralPath $java)) { throw 'JAVA_HOME must point to a JDK 21 installation.' }
    $temporaryDirectory = Join-Path ([IO.Path]::GetTempPath()) ("flowora-test-fixtures-" + [guid]::NewGuid())
    New-Item -ItemType Directory -Path $temporaryDirectory | Out-Null
    try {
        $classpathFile = Join-Path $temporaryDirectory 'classpath.txt'
        $sourceFile = Join-Path $temporaryDirectory 'FloworaFixtureBcrypt.java'
        [IO.File]::WriteAllText($sourceFile, @'
import java.io.BufferedReader;
import java.io.InputStreamReader;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class FloworaFixtureBcrypt {
    public static void main(String[] args) throws Exception {
        String value = new BufferedReader(new InputStreamReader(System.in)).readLine();
        if (value == null) throw new IllegalArgumentException("password is required");
        System.out.print(new BCryptPasswordEncoder().encode(value));
    }
}
'@, [Text.UTF8Encoding]::new($false))

        $previousJavaHome = $env:JAVA_HOME
        try {
            $env:JAVA_HOME = $JavaHome
            & mvn.cmd -q -f (Join-Path $BackendRoot 'pom.xml') dependency:build-classpath "-Dmdep.outputFile=$classpathFile" | Out-Null
            if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath $classpathFile)) {
                throw 'Unable to build the backend dependency classpath.'
            }
        }
        finally { $env:JAVA_HOME = $previousJavaHome }

        $pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($Password)
        try {
            $plainText = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer)
            if ($plainText.Length -lt 8 -or $plainText.Length -gt 128 -or
                    $plainText -notmatch '[a-z]' -or $plainText -notmatch '[A-Z]' -or $plainText -notmatch '[0-9]') {
                throw 'Initial password does not satisfy the application password policy.'
            }
            $hash = $plainText | & $java --class-path (Get-Content -Raw -LiteralPath $classpathFile) $sourceFile
            if ($LASTEXITCODE -ne 0 -or $hash -notmatch '^\$2[aby]\$[0-9]{2}\$[./A-Za-z0-9]{53}$') {
                throw 'BCrypt generation failed.'
            }
            return [string]$hash
        }
        finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer) }
    }
    finally { Remove-Item -LiteralPath $temporaryDirectory -Recurse -Force -ErrorAction SilentlyContinue }
}

function Assert-RequiredColumns {
    param([hashtable]$Connection)

    $required = @{
        employee = @('id', 'employee_no', 'user_id', 'account_status', 'status', 'hire_date', 'hire_type', 'version', 'is_deleted', 'creator_id', 'updater_id')
        employee_personal_info = @('id', 'employee_id', 'name', 'gender', 'phone', 'email', 'id_card', 'is_deleted', 'creator_id', 'updater_id')
        employee_work_info = @('id', 'employee_id', 'department_id', 'position_id', 'job_level', 'effective_start_date', 'version', 'is_deleted', 'creator_id', 'updater_id')
        organization_node = @('id', 'node_type', 'business_id', 'status', 'version', 'is_deleted', 'creator_id', 'updater_id')
        organization_node_relation = @('id', 'parent_node_id', 'child_node_id', 'relation_type', 'sort_order', 'node_level', 'department_level', 'node_path', 'effective_start_time', 'current_flag', 'version', 'creator_id', 'updater_id')
        sys_user = @('id', 'employee_no', 'password_hash', 'real_name', 'employee_id', 'email', 'mobile', 'status', 'first_login', 'failed_login_count', 'token_version', 'password_update_time', 'is_deleted', 'creator_id', 'updater_id')
        sys_user_role = @('id', 'user_id', 'role_id', 'is_deleted', 'creator_id', 'updater_id')
        employee_no_sequence = @('id', 'year', 'dept_code', 'current_seq', 'version')
    }
    $tableList = ($required.Keys | ForEach-Object { ConvertTo-SqlString $_ }) -join ','
    $rows = Invoke-MySql -Sql "SELECT table_name, column_name FROM information_schema.columns WHERE table_schema = '$DatabaseName' AND table_name IN ($tableList);" @Connection
    $actual = @{}
    foreach ($row in $rows) {
        $parts = $row -split "`t", 2
        if ($parts.Count -eq 2) {
            if (-not $actual.ContainsKey($parts[0])) { $actual[$parts[0]] = [System.Collections.Generic.HashSet[string]]::new() }
            [void]$actual[$parts[0]].Add($parts[1])
        }
    }
    foreach ($table in $required.Keys) {
        foreach ($column in $required[$table]) {
            if (-not $actual.ContainsKey($table) -or -not $actual[$table].Contains($column)) {
                throw "Required schema column is missing: $table.$column"
            }
        }
    }
}

$environment = Read-EnvFile -Path $EnvFile
$jdbcUrl = Require-EnvValue -Values $environment -Key 'DB_URL'
$connection = @{
    HostName = (Get-MySqlEndpoint -JdbcUrl $jdbcUrl).Host
    Port = (Get-MySqlEndpoint -JdbcUrl $jdbcUrl).Port
    User = Require-EnvValue -Values $environment -Key 'DB_USERNAME'
    Password = Require-EnvValue -Values $environment -Key 'DB_PASSWORD'
}
$javaHome = Require-EnvValue -Values $environment -Key 'JAVA_HOME'

if ($ConfirmDatabaseName -and $ConfirmDatabaseName -cne $DatabaseName) {
    throw "-ConfirmDatabaseName must exactly equal $DatabaseName"
}

Assert-RequiredColumns -Connection $connection
$fixtureNos = ($Fixtures | ForEach-Object { ConvertTo-SqlString $_.EmployeeNo }) -join ','
$fixtureUserIds = ($Fixtures | ForEach-Object { $_.UserId }) -join ','
$fixtureEmployeeIds = ($Fixtures | ForEach-Object { $_.EmployeeId }) -join ','
$fixtureNodeIds = ($Fixtures | ForEach-Object { $_.OrganizationNodeId }) -join ','
$fixtureRelationIds = ($Fixtures | ForEach-Object { $_.RelationId }) -join ','
$fixtureUserRoleIds = ($Fixtures | ForEach-Object { $_.UserRoleId }) -join ','
$fixtureSequenceIds = ($Fixtures | Where-Object { $null -ne $_.SequenceId } | ForEach-Object { $_.SequenceId }) -join ','
$roleCodes = ($Fixtures | ForEach-Object { ConvertTo-SqlString $_.RoleCode }) -join ','
$departmentIds = ($Fixtures | ForEach-Object { $_.DepartmentId } | Select-Object -Unique) -join ','
$departmentNodeIds = ($Fixtures | ForEach-Object { $_.DepartmentNodeId } | Select-Object -Unique) -join ','
$positionIds = ($Fixtures | ForEach-Object { $_.PositionId } | Select-Object -Unique) -join ','
$roleBindingPredicates = ($Fixtures | ForEach-Object {
    "(ur.id = $($_.UserRoleId) AND u.employee_no = $(ConvertTo-SqlString $_.EmployeeNo) AND r.role_code = $(ConvertTo-SqlString $_.RoleCode))"
}) -join ' OR '

$preflightSql = @"
SELECT
    (SELECT COUNT(*) FROM flyway_schema_history WHERE version = '$BaselineVersion' AND success = 1) AS baseline_ok,
    (SELECT COUNT(*) FROM flyway_schema_history WHERE success = 0) AS failed_history,
    (SELECT COUNT(*) FROM sys_role WHERE role_code IN ($roleCodes) AND is_deleted = 0) AS roles_ok,
    (SELECT COUNT(*) FROM department WHERE id IN ($departmentIds) AND is_deleted = 0) AS departments_ok,
    (SELECT COUNT(*) FROM organization_node WHERE id IN ($departmentNodeIds) AND node_type = 'DEPARTMENT' AND is_deleted = 0) AS department_nodes_ok,
    (SELECT COUNT(*) FROM position WHERE id IN ($positionIds) AND is_deleted = 0) AS positions_ok,
    (SELECT COUNT(*) FROM sys_user WHERE id IN ($fixtureUserIds) OR employee_no IN ($fixtureNos)) AS user_collisions,
    (SELECT COUNT(*) FROM employee WHERE id IN ($fixtureEmployeeIds) OR employee_no IN ($fixtureNos)) AS employee_collisions,
    (SELECT COUNT(*) FROM employee_personal_info WHERE id IN ($fixtureEmployeeIds)) AS personal_collisions,
    (SELECT COUNT(*) FROM employee_work_info WHERE id IN ($fixtureEmployeeIds)) AS work_collisions,
    (SELECT COUNT(*) FROM organization_node WHERE id IN ($fixtureNodeIds)) AS node_collisions,
    (SELECT COUNT(*) FROM organization_node_relation WHERE id IN ($fixtureRelationIds)) AS relation_collisions,
    (SELECT COUNT(*) FROM sys_user_role WHERE id IN ($fixtureUserRoleIds)) AS role_collisions,
    (SELECT COUNT(*) FROM employee_no_sequence WHERE id IN ($fixtureSequenceIds)) AS sequence_id_collisions,
    (SELECT COUNT(*) FROM department WHERE id = 310000000000000002 AND manager_id IS NOT NULL) AS manager_collision;
"@
$preflight = @(Invoke-MySql -Sql $preflightSql @connection | Select-Object -First 1) -split "`t"
if ($preflight.Count -ne 15) { throw 'Unexpected clean-test-account preflight result.' }
$values = $preflight | ForEach-Object { [int]$_ }
if ($values[0] -ne 1 -or $values[1] -ne 0 -or $values[2] -ne $Fixtures.Count -or
        $values[3] -ne 4 -or $values[4] -ne 4 -or $values[5] -ne 3) {
    throw 'The target database is not at the expected clean baseline or reference seed state.'
}
$collisionValues = @($values | Select-Object -Skip 6)
$cleanCollisionValues = @(0, 0, 0, 0, 0, 0, 0, 0, 0)
$installedCollisionValues = @(4, 4, 4, 4, 4, 4, 4, 3, 1)
$isClean = (@(Compare-Object -ReferenceObject $cleanCollisionValues -DifferenceObject $collisionValues).Count -eq 0)
$isInstalled = (@(Compare-Object -ReferenceObject $installedCollisionValues -DifferenceObject $collisionValues).Count -eq 0)

$sequenceRows = @{}
$sequenceResult = Invoke-MySql -Sql "SELECT dept_code, current_seq FROM employee_no_sequence WHERE year = 2026 AND dept_code IN ('01','02','05','06');" @connection
foreach ($row in $sequenceResult) {
    $parts = $row -split "`t", 2
    if ($parts.Count -eq 2) { $sequenceRows[$parts[0]] = [int]$parts[1] }
}
foreach ($fixture in $Fixtures) {
    $actual = if ($sequenceRows.ContainsKey($fixture.DepartmentCode)) { $sequenceRows[$fixture.DepartmentCode] } else { 0 }
    $expected = if ($isClean) { $fixture.ExpectedSequence } elseif ($isInstalled) { $fixture.NextSequence } else { -1 }
    if ($actual -ne $expected) {
        throw "Employee-number sequence is not clean for department code $($fixture.DepartmentCode)."
    }
}

Write-Host "Mode: $($(if ($Execute) { 'EXECUTE' } else { 'AUDIT ONLY' }))"
Write-Host "Target database: $DatabaseName"
Write-Host "Fixture accounts: $($Fixtures.Count)"
foreach ($fixture in $Fixtures) { Write-Host "  $($fixture.RoleCode): $($fixture.EmployeeNo) ($($fixture.Label))" }
Write-Host 'Secrets: loaded only when execute mode generates BCrypt hashes; never displayed.'

if (-not $isClean -and -not $isInstalled) {
    throw 'Test-account fixture IDs, employee numbers, sequences, or the manager slot are partially occupied. Refusing to infer a safe repair.'
}
if ($isInstalled) {
    $installedSql = @"
SELECT
    (SELECT COUNT(*) FROM sys_user WHERE employee_no IN ($fixtureNos) AND is_deleted = 0) AS users_created,
    (SELECT COUNT(*) FROM employee WHERE employee_no IN ($fixtureNos) AND is_deleted = 0 AND user_id IS NOT NULL) AS employees_bound,
    (SELECT COUNT(*) FROM employee_personal_info WHERE employee_id IN ($fixtureEmployeeIds) AND is_deleted = 0) AS personal_created,
    (SELECT COUNT(*) FROM employee_work_info WHERE employee_id IN ($fixtureEmployeeIds) AND is_deleted = 0) AS work_created,
    (SELECT COUNT(*) FROM organization_node WHERE id IN ($fixtureNodeIds) AND node_type = 'EMPLOYEE' AND is_deleted = 0) AS nodes_created,
    (SELECT COUNT(*) FROM organization_node_relation WHERE id IN ($fixtureRelationIds) AND current_flag = 1) AS relations_created,
    (SELECT COUNT(*) FROM sys_user_role ur JOIN sys_user u ON u.id = ur.user_id JOIN sys_role r ON r.id = ur.role_id WHERE ur.is_deleted = 0 AND ($roleBindingPredicates)) AS role_bindings_created,
    (SELECT COUNT(*) FROM department WHERE id = 310000000000000002 AND manager_id = 499000000000000103) AS manager_bound;
"@
    $installedResult = @(Invoke-MySql -Sql $installedSql @connection | Select-Object -First 1) -split "`t"
    $installedCounts = @($installedResult | Select-Object -First 7 | ForEach-Object { [int]$_ })
    if ($installedResult.Count -ne 8 -or (@($installedCounts | Where-Object { $_ -ne 4 }).Count -ne 0) -or [int]$installedResult[7] -ne 1) {
        throw 'Existing test-account fixture is incomplete or has drifted; refusing any automatic repair.'
    }
    if ($Execute) {
        throw 'Role fixtures are already installed and verified. Re-run without -Execute for audit only.'
    }
    Write-Host 'Existing role fixtures are complete and verified. No database operation was performed.'
    exit 0
}

if (-not $Execute) {
    Write-Host 'No database operation was performed. Use -Execute with the exact confirmation name after reviewing this account list.'
    exit 0
}
if ($ConfirmDatabaseName -cne $DatabaseName) {
    throw "-ConfirmDatabaseName must exactly equal $DatabaseName"
}

$password = if ($null -ne $InitialPassword) { $InitialPassword } else { Read-Host 'Initial test-account password' -AsSecureString }
$passwordHash = Get-BcryptHash -Password $password -JavaHome $javaHome
$passwordHashSql = ConvertTo-SqlString $passwordHash

$statements = [System.Collections.Generic.List[string]]::new()
foreach ($fixture in $Fixtures) {
    $employeeNo = ConvertTo-SqlString $fixture.EmployeeNo
    $name = ConvertTo-SqlString $fixture.Name
    $email = ConvertTo-SqlString $fixture.Email
    $mobile = ConvertTo-SqlString $fixture.Mobile
    $roleCode = ConvertTo-SqlString $fixture.RoleCode
    $hireDate = "'2026-07-18'"
    [void]$statements.Add(@"
INSERT INTO employee (id, employee_no, user_id, account_status, status, hire_date, hire_type, version, is_deleted, creator_id, updater_id)
VALUES ($($fixture.EmployeeId), $employeeNo, NULL, 'ACTIVE', 2, $hireDate, 1, 0, 0, 0, 0);
INSERT INTO employee_personal_info (id, employee_id, name, gender, phone, email, id_card, is_deleted, creator_id, updater_id)
VALUES ($($fixture.EmployeeId), $($fixture.EmployeeId), $name, 0, $mobile, $email, '', 0, 0, 0);
INSERT INTO employee_work_info (id, employee_id, department_id, position_id, job_level, effective_start_date, version, is_deleted, creator_id, updater_id)
VALUES ($($fixture.EmployeeId), $($fixture.EmployeeId), $($fixture.DepartmentId), $($fixture.PositionId), 'P1', $hireDate, 0, 0, 0, 0);
INSERT INTO organization_node (id, node_type, business_id, status, version, is_deleted, creator_id, updater_id)
VALUES ($($fixture.OrganizationNodeId), 'EMPLOYEE', $($fixture.EmployeeId), 'ACTIVE', 0, 0, 0, 0);
INSERT INTO organization_node_relation (id, parent_node_id, child_node_id, relation_type, sort_order, node_level, department_level, node_path, effective_start_time, current_flag, version, creator_id, updater_id)
VALUES ($($fixture.RelationId), $($fixture.DepartmentNodeId), $($fixture.OrganizationNodeId), 'PRIMARY', 10, 2, NULL, '/$($fixture.DepartmentNodeId)/$($fixture.OrganizationNodeId)/', CONCAT($hireDate, ' 00:00:00'), 1, 0, 0, 0);
INSERT INTO sys_user (id, employee_no, password_hash, real_name, employee_id, email, mobile, status, first_login, failed_login_count, token_version, password_update_time, is_deleted, creator_id, updater_id)
VALUES ($($fixture.UserId), $employeeNo, $passwordHashSql, $name, $($fixture.EmployeeId), $email, $mobile, 'ACTIVE', 0, 0, 1, CURRENT_TIMESTAMP, 0, 0, 0);
UPDATE employee SET user_id = $($fixture.UserId) WHERE id = $($fixture.EmployeeId);
INSERT INTO sys_user_role (id, user_id, role_id, is_deleted, creator_id, updater_id)
SELECT $($fixture.UserRoleId), $($fixture.UserId), id, 0, 0, 0 FROM sys_role WHERE role_code = $roleCode AND is_deleted = 0;
"@)
    if ($null -eq $fixture.SequenceId) {
        [void]$statements.Add("UPDATE employee_no_sequence SET current_seq = $($fixture.NextSequence), version = version + 1 WHERE year = 2026 AND dept_code = '$($fixture.DepartmentCode)' AND current_seq = $($fixture.ExpectedSequence);")
    }
    else {
        [void]$statements.Add("INSERT INTO employee_no_sequence (id, year, dept_code, current_seq, version) VALUES ($($fixture.SequenceId), 2026, '$($fixture.DepartmentCode)', $($fixture.NextSequence), 0);")
    }
    if ($fixture.AssignDepartmentManager) {
        [void]$statements.Add("UPDATE department SET manager_id = $($fixture.EmployeeId) WHERE id = $($fixture.DepartmentId) AND manager_id IS NULL;")
    }
}

$verificationSql = @"
SELECT
    (SELECT COUNT(*) FROM sys_user WHERE employee_no IN ($fixtureNos) AND is_deleted = 0) AS users_created,
    (SELECT COUNT(*) FROM employee WHERE employee_no IN ($fixtureNos) AND is_deleted = 0 AND user_id IS NOT NULL) AS employees_bound,
    (SELECT COUNT(*) FROM employee_personal_info WHERE employee_id IN ($fixtureEmployeeIds) AND is_deleted = 0) AS personal_created,
    (SELECT COUNT(*) FROM employee_work_info WHERE employee_id IN ($fixtureEmployeeIds) AND is_deleted = 0) AS work_created,
    (SELECT COUNT(*) FROM organization_node WHERE id IN ($fixtureNodeIds) AND node_type = 'EMPLOYEE' AND is_deleted = 0) AS nodes_created,
    (SELECT COUNT(*) FROM organization_node_relation WHERE id IN ($fixtureRelationIds) AND current_flag = 1) AS relations_created,
    (SELECT COUNT(*) FROM sys_user_role WHERE id IN ($fixtureUserRoleIds) AND is_deleted = 0) AS role_bindings_created,
    (SELECT COUNT(*) FROM department WHERE id = 310000000000000002 AND manager_id = 499000000000000103) AS manager_bound;
"@

$writeSql = "START TRANSACTION;" + [Environment]::NewLine + ($statements -join [Environment]::NewLine) + $verificationSql + [Environment]::NewLine + 'COMMIT;'
$result = @(Invoke-MySql -Sql $writeSql @connection -Sensitive | Select-Object -Last 1) -split "`t"
$closureCounts = @($result | Select-Object -First 7 | ForEach-Object { [int]$_ })
if ($result.Count -ne 8 -or (@($closureCounts | Where-Object { $_ -ne 4 }).Count -ne 0) -or [int]$result[7] -ne 1) {
    throw 'Fixture write verification did not produce the expected closure counts.'
}

Write-Host 'Clean development role fixtures were created successfully.'
Write-Host 'Created roles: CEO, DEPARTMENT_MANAGER, HR_SPECIALIST, FINANCE_SPECIALIST.'
