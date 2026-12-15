package br.edu.ifrn.achados;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.servlet.ModelAndView;

@Controller
public class PaginaController {
    // Demonstra Controller + ModelAndView + Thymeleaf sem alterar a interface principal.
    @GetMapping("/conceitos/{topico}")
    public ModelAndView conceitos(@PathVariable String topico) {
        ModelAndView pagina = new ModelAndView("conceitos");
        pagina.addObject("topico", topico);
        pagina.addObject("projeto", "Achados e Perdidos - IFRN Campus Lajes");
        return pagina;
    }

    @GetMapping("/ir-inicio")
    public String redirecionar() { return "redirect:/"; }

    @GetMapping("/encaminhar-inicio")
    public String encaminhar() { return "forward:/"; }
}
