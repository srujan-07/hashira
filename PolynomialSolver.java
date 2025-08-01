import java.math.BigInteger;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.*;
import java.io.*;

public class PolynomialSolver {

    static class Point {
        BigInteger x;
        BigInteger y;
        Point(BigInteger x, BigInteger y) {
            this.x = x;
            this.y = y;
        }
    }

    static BigInteger baseToDecimal(String val, int base) {
        return new BigInteger(val, base);
    }

    static BigInteger lagrangeInterpolation(List<Point> points, int k) {
        BigDecimal result = BigDecimal.ZERO;
        MathContext mc = new MathContext(50, RoundingMode.HALF_UP);

        for (int i = 0; i < k; i++) {
            BigInteger xi = points.get(i).x;
            BigInteger yi = points.get(i).y;

            BigDecimal numerator = BigDecimal.ONE;
            BigDecimal denominator = BigDecimal.ONE;

            for (int j = 0; j < k; j++) {
                if (i != j) {
                    BigInteger xj = points.get(j).x;
                    numerator = numerator.multiply(new BigDecimal(xj.negate()));
                    denominator = denominator.multiply(new BigDecimal(xi.subtract(xj)));
                }
            }

            BigDecimal term = new BigDecimal(yi).multiply(numerator.divide(denominator, mc));
            result = result.add(term);
        }

        return result.toBigInteger();
    }

    public static void main(String[] args) {
        if (args.length < 1) {
            System.err.println("Usage: java PolynomialSolver <input.json>");
            return;
        }

        String filePath = args[0];

        try {
            // Read JSON file
            Scanner sc = new Scanner(new File(filePath));
            StringBuilder jsonBuilder = new StringBuilder();
            while (sc.hasNextLine()) {
                jsonBuilder.append(sc.nextLine());
            }
            sc.close();

            String json = jsonBuilder.toString();

            // Extract n and k from the keys section
            int keysStart = json.indexOf("\"keys\":");
            int keysEnd = json.indexOf("}", keysStart);
            String keysSection = json.substring(keysStart, keysEnd);
            
            int n = Integer.parseInt(keysSection.replaceAll(".*\"n\":\\s*(\\d+).*", "$1"));
            int k = Integer.parseInt(keysSection.replaceAll(".*\"k\":\\s*(\\d+).*", "$1"));

            List<Point> points = new ArrayList<>();

            // Find all numbered sections like "1": { ... }
            for (int i = 1; i <= 20; i++) {
                String pattern = "\"" + i + "\":\\s*\\{[^}]*\\}";
                java.util.regex.Pattern p = java.util.regex.Pattern.compile(pattern);
                java.util.regex.Matcher m = p.matcher(json);
                
                if (m.find()) {
                    String section = m.group();
                    
                    // Extract base
                    java.util.regex.Pattern basePattern = java.util.regex.Pattern.compile("\"base\":\\s*\"(\\d+)\"");
                    java.util.regex.Matcher baseMatcher = basePattern.matcher(section);
                    if (!baseMatcher.find()) continue;
                    int base = Integer.parseInt(baseMatcher.group(1));
                    
                    // Extract value
                    java.util.regex.Pattern valuePattern = java.util.regex.Pattern.compile("\"value\":\\s*\"([^\"]+)\"");
                    java.util.regex.Matcher valueMatcher = valuePattern.matcher(section);
                    if (!valueMatcher.find()) continue;
                    String value = valueMatcher.group(1);
                    
                    BigInteger x = BigInteger.valueOf(i);
                    BigInteger y = baseToDecimal(value, base);
                    points.add(new Point(x, y));
                    
                    System.out.printf("Decoded point: x=%d, encoded_y=%s (base %d), decoded_y=%s\n", 
                                    i, value, base, y.toString());
                }
            }

            if (points.size() < k) {
                throw new RuntimeException("Not enough points found! Need " + k + " but found " + points.size());
            }

            // Sort by x to ensure stable ordering
            points.sort(Comparator.comparing(p -> p.x));

            // Apply interpolation on first k points
            List<Point> selected = points.subList(0, k);
            BigInteger secret = lagrangeInterpolation(selected, k);

            System.out.println("\n=== RESULT ===");
            System.out.printf("Total points provided (n): %d\n", n);
            System.out.printf("Minimum points needed (k): %d\n", k);
            System.out.println("Selected points for interpolation:");
            for (Point p : selected) {
                System.out.printf("  (%s, %s)\n", p.x.toString(), p.y.toString());
            }
            System.out.println("\nSecret (f(0)) = " + secret);
            
            // Verification
            System.out.println("\n=== VERIFICATION ===");
            boolean allMatch = verifyLagrangeInterpolation(selected);
            System.out.println("Verification: " + (allMatch ? "✓ PASSED" : "✗ FAILED"));
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    // Verification method using Lagrange interpolation
    static boolean verifyLagrangeInterpolation(List<Point> points) {
        boolean allMatch = true;
        MathContext mc = new MathContext(50, RoundingMode.HALF_UP);
        
        System.out.println("Verifying that interpolated polynomial passes through all points:");
        
        for (Point testPoint : points) {
            BigInteger testX = testPoint.x;
            BigInteger expectedY = testPoint.y;
            
            // Calculate P(testX) using Lagrange interpolation
            BigDecimal calculatedY = BigDecimal.ZERO;
            
            for (int i = 0; i < points.size(); i++) {
                BigInteger xi = points.get(i).x;
                BigInteger yi = points.get(i).y;
                
                // Calculate Lagrange basis polynomial Li(testX)
                BigDecimal li = BigDecimal.ONE;
                for (int j = 0; j < points.size(); j++) {
                    if (i != j) {
                        BigInteger xj = points.get(j).x;
                        BigDecimal numerator = new BigDecimal(testX.subtract(xj));
                        BigDecimal denominator = new BigDecimal(xi.subtract(xj));
                        li = li.multiply(numerator.divide(denominator, mc));
                    }
                }
                
                calculatedY = calculatedY.add(new BigDecimal(yi).multiply(li));
            }
            
            BigInteger calcYInt = calculatedY.toBigInteger();
            boolean matches = expectedY.equals(calcYInt);
            
            System.out.printf("P(%s) = %s, Expected: %s, Match: %s\n", 
                            testX.toString(), calcYInt.toString(), expectedY.toString(), 
                            matches ? "✓" : "✗");
            
            if (!matches) {
                allMatch = false;
            }
        }
        
        return allMatch;
    }
}
