package academy.dealradar.config;

public record ProductConfig(String id, long targetPriceMinor) {
    public ProductConfig {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Не указан id товара");
        }
        if (targetPriceMinor < 0) {
            throw new IllegalArgumentException("Целевая цена товара " + id + " не может быть отрицательной");
        }
    }
}
