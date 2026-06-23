package io.github.jroom36.notes;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class CalculatorTools {
    @Tool(name = "sum_expenses", description = "Sums a list of monetary amounts in dollars and returns the total using exact BigDecimal arithmetic")
    public String sumExpenses(
            @ToolParam(description = "List of dollar amounts as strings, e.g., ['$13.65', '$5.70']") List<String> amounts) {
        log.info("sum_expenses tool called with {}", amounts);

        BigDecimal total = BigDecimal.ZERO;
        List<String> errors = new ArrayList<>();

        for (String amount : amounts) {
            try {
                String cleaned = amount.replace("$", "").replace(",", "").trim();
                total = total.add(new BigDecimal(cleaned));
            } catch (NumberFormatException e) {
                errors.add(amount);
            }
        }

        if (!errors.isEmpty()) {
            return "Error: Invalid amounts - " + String.join(", ", errors);
        }

        return String.format("$%.2f", total);
    }
}