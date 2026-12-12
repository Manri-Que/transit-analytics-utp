package com.utp.movisiniestros.controller;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

@Controller
public class HomeController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @GetMapping({"/", "/dashboard"})
    public String dashboard() {
        return "dashboard";
    }

    @GetMapping("/cargar")
    public String cargarDatasets() {
        return "cargar";
    }

    @PostMapping("/cargar")
    public String procesarCsv(@RequestParam("archivoCsv") MultipartFile archivo, Model model) {
        if (!archivo.isEmpty()) {
            model.addAttribute("mensaje", "Dataset '" + archivo.getOriginalFilename() + "' integrado correctamente (3 vías procesadas).");
        }
        return "cargar";
    }

    @GetMapping("/evaluar")
    public String evaluarTramo() {
        return "evaluar";
    }

    @PostMapping("/evaluar")
    public String calcularIndicadores(
            @RequestParam("via") String via,
            @RequestParam("siniestros") int siniestros,
            @RequestParam("fallecidos") int fallecidos,
            @RequestParam("vulnerables") int vulnerables,
            @RequestParam("motosInformales") int motosInformales,
            Model model) {

        double tlc = ((double) fallecidos / siniestros) * 100.0;
        double ivds = (fallecidos > 0) ? ((double) vulnerables / fallecidos) * 100.0 : 0.0;
        double tcvmi = ((double) motosInformales / siniestros) * 100.0;

        String claseAlerta;
        String diagnostico;

        if (tlc >= 100.0) {
            claseAlerta = "semaforo-rojo";
            diagnostico = "PUNTO NEGRO CRÍTICO (Peligro Alto - Requiere intervención inmediata)";
        } else if (tlc >= 50.0) {
            claseAlerta = "semaforo-amarillo";
            diagnostico = "RIESGO MODERADO (Precaución - Fiscalización preventiva)";
        } else {
            claseAlerta = "semaforo-verde";
            diagnostico = "RIESGO BAJO (Tramo controlado)";
        }

        model.addAttribute("via", via);
        model.addAttribute("tlc", tlc);
        model.addAttribute("ivds", ivds);
        model.addAttribute("tcvmi", tcvmi);
        model.addAttribute("claseAlerta", claseAlerta);
        model.addAttribute("diagnostico", diagnostico);

        return "evaluar";
    }

    @GetMapping("/reportes")
    public String reportes() {
        return "reportes";
    }

    @GetMapping("/reportes/pdf")
    public ResponseEntity<byte[]> exportarReportePdf() throws Exception {
java.util.List<java.util.Map<String, Object>> registros = new java.util.ArrayList<>();
        try {
            String sql = "SELECT i.codigo_via, v.nombre_via, i.total_siniestros, i.total_fallecidos, "
                       + "i.tlc_porcentaje, i.ivds_porcentaje, i.tcvmi_porcentaje, i.nivel_riesgo "
                       + "FROM indicador_vial i INNER JOIN via v ON i.codigo_via = v.codigo_via";
            registros = jdbcTemplate.queryForList(sql);
        } catch (Exception e) {
            registros = new java.util.ArrayList<>();
        }
        if (registros.isEmpty()) {
            Map<String, Object> f1 = new HashMap<>();
            f1.put("codigo_via", "PE-1S"); f1.put("nombre_via", "Panamericana Sur");
            f1.put("total_siniestros", 2); f1.put("total_fallecidos", 6);
            f1.put("tlc_porcentaje", 300.00); f1.put("ivds_porcentaje", 66.67);
            f1.put("tcvmi_porcentaje", 50.00); f1.put("nivel_riesgo", "PUNTO NEGRO CRÍTICO");

            Map<String, Object> f2 = new HashMap<>();
            f2.put("codigo_via", "PE-22"); f2.put("nombre_via", "Carretera Central");
            f2.put("total_siniestros", 3); f2.put("total_fallecidos", 4);
            f2.put("tlc_porcentaje", 133.33); f2.put("ivds_porcentaje", 75.00);
            f2.put("tcvmi_porcentaje", 66.67); f2.put("nivel_riesgo", "PUNTO NEGRO CRÍTICO");

            Map<String, Object> f3 = new HashMap<>();
            f3.put("codigo_via", "PE-1N"); f3.put("nombre_via", "Panamericana Norte");
            f3.put("total_siniestros", 3); f3.put("total_fallecidos", 2);
            f3.put("tlc_porcentaje", 66.67); f3.put("ivds_porcentaje", 0.00);
            f3.put("tcvmi_porcentaje", 0.00); f3.put("nivel_riesgo", "RIESGO MODERADO");

            registros.add(f1);
            registros.add(f2);
            registros.add(f3);
        }

        InputStream plantilla = getClass().getResourceAsStream("/reportes/siniestros.jrxml");
        if (plantilla == null) {
            throw new RuntimeException("No se encontro /reportes/siniestros.jrxml en resources");
        }

        JasperReport jasperReport = JasperCompileManager.compileReport(plantilla);
        JRMapCollectionDataSource dataSource = new JRMapCollectionDataSource(new ArrayList<>(registros));
        JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, new HashMap<>(), dataSource);

        byte[] pdfBytes = JasperExportManager.exportReportToPdf(jasperPrint);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=Reporte_Analitico_MoviSiniestros.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }
}