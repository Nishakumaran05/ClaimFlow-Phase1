
package ClaimFlow.claimflow_backend.loader;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

@Component
public class DataCorrectionService {

    public Map<String, String> correctRow(
            Map<String, String> originalRow) {

        // Create a copy of the original row
        Map<String, String> correctedRow =
                new LinkedHashMap<>(originalRow);

        // Remove leading and trailing spaces
        for (Map.Entry<String, String> entry
                : correctedRow.entrySet()) {

            String value = entry.getValue();

            if (value != null) {
                entry.setValue(value.trim());
            }
        }

        return correctedRow;
    }
}

