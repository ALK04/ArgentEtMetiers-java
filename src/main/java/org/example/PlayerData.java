package org.example;

import java.util.HashMap;
import java.util.Map;

public class PlayerData {
    private double balance = 0;
    private Job job = null;
    private long lastJobChange = 0; // pour le délai de changement de métier

    // On garde les XP et Level par métier
    private final Map<Job, Integer> xpByJob = new HashMap<>();
    private final Map<Job, Integer> levelByJob = new HashMap<>();

    public double getBalance() { return balance; }
    public void addBalance(double amount) { balance += amount; }
    public void removeBalance(double amount) { balance = Math.max(0, balance - amount); }

    public Job getJob() { return job; }

    // Change le métier et enregistre le temps du changement
    public void setJob(Job job) {
        if (this.job != job) {
            this.job = job;
            lastJobChange = System.currentTimeMillis();
        }
    }

    // Vérifie si le joueur peut changer de métier
    public boolean canChangeJob() {
        long delay = 60 * 60 * 1000; // 1 heure en ms
        return System.currentTimeMillis() - lastJobChange >= delay;
    }

    // XP et Level pour le métier actuel
    public int getXp() {
        return xpByJob.getOrDefault(job, 0);
    }

    public void addXp(int amount) {
        int current = xpByJob.getOrDefault(job, 0);
        xpByJob.put(job, current + amount);
    }

    public void resetXp() {
        xpByJob.put(job, 0);
    }

    public int getLevel() {
        return levelByJob.getOrDefault(job, 1);
    }

    public void levelUp() {
        int current = levelByJob.getOrDefault(job, 1);
        levelByJob.put(job, current + 1);
    }

    public void addXp(Job job, int amount) {
        int current = xpByJob.getOrDefault(job, 0);
        xpByJob.put(job, current + amount);
    }

    public void levelUp(Job job) {
        int current = levelByJob.getOrDefault(job, 1);
        levelByJob.put(job, current + 1);
    }


    // Méthodes pour XP/Level d’un métier spécifique (optionnel)
    public int getXp(Job job) { return xpByJob.getOrDefault(job, 0); }
    public int getLevel(Job job) { return levelByJob.getOrDefault(job, 1); }
}
