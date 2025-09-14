package org.example;

import org.bukkit.Bukkit;
import org.bukkit.Location;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class Faction {
    private final String name;
    private UUID owner;
    private final Set<UUID> members = new HashSet<>();
    private final Set<String> claimedChunks = new HashSet<>(); // format world:x:z
    private Location home; // nullable

    public Faction(String name, UUID owner) {
        this.name = name;
        this.owner = owner;
        this.members.add(owner);
    }

    public String getName() { return name; }
    public UUID getOwner() { return owner; }
    public void setOwner(UUID owner) { this.owner = owner; }

    public Set<UUID> getMembers() { return members; }
    public boolean isMember(UUID uuid) { return members.contains(uuid); }
    public void addMember(UUID uuid) { members.add(uuid); }
    public void removeMember(UUID uuid) { members.remove(uuid); }

    public Set<String> getClaims() { return claimedChunks; }
    public void addClaim(String chunkKey) { claimedChunks.add(chunkKey); }
    public void removeClaim(String chunkKey) { claimedChunks.remove(chunkKey); }
    public boolean hasClaim(String chunkKey) { return claimedChunks.contains(chunkKey); }
    public int claimCount() { return claimedChunks.size(); }

    public Location getHome() { return home; }
    public void setHome(Location home) { this.home = home; }

    // util
    public boolean isOwnerOrMember(UUID uuid) {
        return owner.equals(uuid) || members.contains(uuid);
    }

    @Override
    public String toString() {
        return "Faction{" + name + ", owner=" + owner + ", members=" + members.size() + ", claims=" + claimedChunks.size() + "}";
    }
}
