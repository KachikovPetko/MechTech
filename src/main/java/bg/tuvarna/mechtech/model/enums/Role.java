package bg.tuvarna.mechtech.model.enums;

public enum Role {
    ADMIN("Администратор"),
    RECEPTIONIST("Рецепционист"),
    MECHANIC("Механик");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
