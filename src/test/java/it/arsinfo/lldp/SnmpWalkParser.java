package it.arsinfo.lldp;

import org.snmp4j.smi.OID;
import org.snmp4j.smi.OctetString;
import org.snmp4j.smi.Variable;
import org.snmp4j.smi.VariableBinding;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SnmpWalkParser {

    private static final Logger LOGGER = Logger.getLogger(SnmpWalkParser.class.getName());

    // Pattern to match: OID = TYPE: VALUE
    private static final Pattern PATTERN = Pattern.compile(
            "^([\\d\\.]+)\\s*=\\s*(\\w+(?:-\\w+)*):\\s*(.+)$"
    );

    /**
     * Parse an SNMP walk file and return list of variable bindings
     */
    public static List<VariableBinding> parseSnmpWalk(String resourcePath) throws IOException {
        List<VariableBinding> bindings = new ArrayList<>();

        try (InputStream is = SnmpWalkParser.class.getResourceAsStream(resourcePath);
             BufferedReader reader = new BufferedReader(new InputStreamReader(is))) {

            String line;
            int lineNumber = 0;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                line = line.trim();

                // Skip empty lines and comments
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }

                try {
                    VariableBinding vb = parseLine(line);
                    if (vb != null) {
                        bindings.add(vb);
                    }
                } catch (Exception e) {
                    LOGGER.warning("Failed to parse line " + lineNumber + ": " + line +
                            " - " + e.getMessage());
                }
            }
        }

        LOGGER.info("Parsed " + bindings.size() + " SNMP bindings from " + resourcePath);
        return bindings;
    }

    /**
     * Parse a single line from snmpwalk output
     */
    private static VariableBinding parseLine(String line) {
        Matcher matcher = PATTERN.matcher(line);

        if (!matcher.matches()) {
            LOGGER.warning("Line doesn't match expected pattern: " + line);
            return null;
        }

        String oidString = matcher.group(1);
        String type = matcher.group(2);
        String value = matcher.group(3);

        OID oid = new OID(oidString);
        Variable variable = parseValue(type, value);

        return new VariableBinding(oid, variable);
    }

    /**
     * Parse the value based on its type
     */
    private static Variable parseValue(String type, String value) {
        switch (type.toUpperCase()) {
            case "STRING":
                // Remove quotes
                return new OctetString(value.replaceAll("^\"|\"$", ""));

            case "HEX-STRING":
                return parseHexString(value);

            case "INTEGER":
            case "INTEGER32":
                return new org.snmp4j.smi.Integer32(Integer.parseInt(value));

            case "COUNTER":
            case "COUNTER32":
                return new org.snmp4j.smi.Counter32(Long.parseLong(value));

            case "COUNTER64":
                return new org.snmp4j.smi.Counter64(Long.parseLong(value));

            case "GAUGE":
            case "GAUGE32":
                return new org.snmp4j.smi.Gauge32(Long.parseLong(value));

            case "TIMETICKS":
                return new org.snmp4j.smi.TimeTicks(Long.parseLong(value));

            case "IPADDRESS":
                return new org.snmp4j.smi.IpAddress(value);

            case "OID":
                return new OID(value);

            default:
                LOGGER.warning("Unknown type: " + type + ", treating as string");
                return new OctetString(value);
        }
    }

    /**
     * Parse hex string format: "04 00 11 22 33 44 55"
     */
    private static Variable parseHexString(String hexString) {
        // Remove any colons, spaces, or "0x" prefixes
        String cleaned = hexString.replaceAll("[:\\s]", "").replaceAll("0x", "");

        // Convert hex string to byte array
        byte[] bytes = new byte[cleaned.length() / 2];
        for (int i = 0; i < bytes.length; i++) {
            int index = i * 2;
            bytes[i] = (byte) Integer.parseInt(cleaned.substring(index, index + 2), 16);
        }

        return new OctetString(bytes);
    }
}