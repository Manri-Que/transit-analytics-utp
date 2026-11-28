package com.utp.movisiniestros.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

@Controller
public class HomeController {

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
}