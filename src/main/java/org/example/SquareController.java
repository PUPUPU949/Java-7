package org.example;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;

@Controller
public class SquareController {

    @GetMapping({"/", "/square"})
    public String squarePage(@RequestParam(required = false) String number, Model model) {
        if (number != null && !number.isBlank()) {
            computeSquare(number, model);
        }
        return "square";
    }

    @PostMapping("/square")
    public String calculateSquare(@RequestParam String number, Model model) {
        computeSquare(number, model);
        return "square";
    }

    private void computeSquare(String rawNumber, Model model) {
        String normalized = rawNumber.trim().replace(',', '.');
        model.addAttribute("number", rawNumber.trim());
        try {
            BigDecimal value = new BigDecimal(normalized);
            BigDecimal squared = value.multiply(value).stripTrailingZeros();
            String formatted = squared.compareTo(BigDecimal.ZERO) == 0
                    ? "0"
                    : squared.toPlainString();
            model.addAttribute("result", formatted);
        } catch (NumberFormatException e) {
            model.addAttribute("error", "Введите корректное число.");
        }
    }
}
