package org.example;

public enum Job {
    LUMBERJACK("§aBûcheron"),
    MINER("§bMineur"),
    HUNTER("§cChasseur"),
    FISHER("§9Pêcheur"),
    FARMER("§eAgriculteur"),
    ENCHANTER("§dEnchanteur"),
    ALCHEMIST("§5Alchimiste");

    private final String display;

    Job(String display) {
        this.display = display;
    }

    public String getDisplay() {
        return display;
    }
}
