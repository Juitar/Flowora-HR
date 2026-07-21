package com.flowora.hr.modules.employee.crypto;
import org.junit.jupiter.api.Test; import static org.assertj.core.api.Assertions.*;
class EmployeeCryptoServiceTest {
 private final EmployeeCryptoService service=new EmployeeCryptoService(new EmployeeCryptoProperties("test-key-that-is-not-a-production-secret"));
 @Test void encryptsWithRandomIvAndDecrypts(){String a=service.encrypt("330102199001011234"),b=service.encrypt("330102199001011234");assertThat(a).isNotEqualTo(b);assertThat(service.decrypt(a)).isEqualTo("330102199001011234");}
 @Test void masksSensitiveValues(){assertThat(SensitiveMasker.phone("13812345678")).isEqualTo("138****5678");assertThat(SensitiveMasker.idCard("330102199001011234")).isEqualTo("3301**********1234");assertThat(SensitiveMasker.bankCard("6222021234561234")).isEqualTo("****1234");}
 @Test void preservesNullValues(){assertThat(service.encrypt(null)).isNull();assertThat(service.decrypt(null)).isNull();}
}
