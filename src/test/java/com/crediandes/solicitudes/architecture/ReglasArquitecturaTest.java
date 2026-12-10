package com.crediandes.solicitudes.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.crediandes.solicitudes.domain.model.ResultadoBuro;
import com.crediandes.solicitudes.domain.model.TipoDocumento;
import com.crediandes.solicitudes.domain.port.out.ConsultaBuroPort;
import com.crediandes.solicitudes.domain.port.out.ConsultaListasRestrictivasPort;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.RestController;

/**
 * Fitness functions de arquitectura hexagonal y calidad estructural (ArchUnit).
 */
@AnalyzeClasses(
        packages = "com.crediandes.solicitudes",
        importOptions = ImportOption.DoNotIncludeTests.class)
public class ReglasArquitecturaTest {

    @ArchTest
    static final ArchRule el_dominio_no_debe_depender_de_spring_ni_jpa =
            noClasses()
                    .that()
                    .resideInAPackage("..domain..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(
                            "org.springframework..",
                            "jakarta.persistence..",
                            "javax.persistence..",
                            "com.fasterxml.jackson..",
                            "io.github.resilience4j..");

    @ArchTest
    static final ArchRule la_aplicacion_no_debe_depender_de_spring_ni_jpa =
            noClasses()
                    .that()
                    .resideInAPackage("..application..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(
                            "org.springframework..",
                            "jakarta.persistence..",
                            "javax.persistence..",
                            "com.fasterxml.jackson..",
                            "io.github.resilience4j..");

    @ArchTest
    static final ArchRule el_dominio_no_debe_depender_de_aplicacion_ni_infraestructura =
            noClasses()
                    .that()
                    .resideInAPackage("..domain..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage("..application..", "..infrastructure..");

    @ArchTest
    static final ArchRule la_aplicacion_no_debe_depender_de_infraestructura =
            noClasses()
                    .that()
                    .resideInAPackage("..application..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAPackage("..infrastructure..");

    @ArchTest
    static final ArchRule adaptadores_web_no_deben_depender_de_adaptadores_de_salida =
            noClasses()
                    .that()
                    .resideInAPackage("..infrastructure.adapter.in..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAPackage("..infrastructure.adapter.out..")
                    .allowEmptyShould(true);

    @ArchTest
    static final ArchRule controladores_rest_solo_en_web_y_con_sufijo_controller =
            classes()
                    .that()
                    .areAnnotatedWith(RestController.class)
                    .should()
                    .resideInAPackage("..infrastructure.adapter.in.web..")
                    .andShould()
                    .haveSimpleNameEndingWith("Controller")
                    .allowEmptyShould(true);

    @ArchTest
    static final ArchRule sin_inyeccion_por_campo = NO_CLASSES_SHOULD_USE_FIELD_INJECTION;

    @ArchTest
    static final ArchRule sin_acceso_a_system_out_ni_system_err =
            NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS;

    @Test
    void puertos_de_buro_y_listas_deben_mantener_sus_firmas_intactas() throws NoSuchMethodException {
        assertTrue(ConsultaBuroPort.class.isInterface());
        Method buroMethod =
                ConsultaBuroPort.class.getDeclaredMethod(
                        "consultarPuntaje", TipoDocumento.class, String.class);
        assertEquals(ResultadoBuro.class, buroMethod.getReturnType());

        assertTrue(ConsultaListasRestrictivasPort.class.isInterface());
        Method listasMethod =
                ConsultaListasRestrictivasPort.class.getDeclaredMethod(
                        "estaReportado", TipoDocumento.class, String.class);
        assertEquals(boolean.class, listasMethod.getReturnType());
    }
}
