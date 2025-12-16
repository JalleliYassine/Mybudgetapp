package com.example.Mybudget;  // Adaptez selon votre package

public class Transaction {
    private String id;
    private String type; // "income" ou "expense"
    private double amount;
    private String description;
    private String date;
    private String userId;  // IMPORTANT pour Firebase

    // Constructeur vide OBLIGATOIRE pour Firebase
    public Transaction() {
        // Firebase a besoin de ce constructeur vide
    }

    // Constructeur complet
    public Transaction(String id, String type, double amount, String description, String date, String userId) {
        this.id = id;
        this.type = type;
        this.amount = amount;
        this.description = description;
        this.date = date;
        this.userId = userId;
    }

    // Getters (Firebase les utilise)
    public String getId() { return id; }
    public String getType() { return type; }
    public double getAmount() { return amount; }
    public String getDescription() { return description; }
    public String getDate() { return date; }
    public String getUserId() { return userId; }

    // Setters (Firebase les utilise)
    public void setId(String id) { this.id = id; }
    public void setType(String type) { this.type = type; }
    public void setAmount(double amount) { this.amount = amount; }
    public void setDescription(String description) { this.description = description; }
    public void setDate(String date) { this.date = date; }
    public void setUserId(String userId) { this.userId = userId; }

    @Override
    public String toString() {
        return description + ": " + (type.equals("income") ? "+" : "-") + "$" + amount;
    }
}