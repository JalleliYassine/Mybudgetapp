package com.example.Mybudget;

import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.QuerySnapshot;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private TextView balanceTextView;
    private Button addIncomeButton, addExpenseButton, logoutButton;
    private ListView transactionsListView;

    private ArrayList<Transaction> transactionsList;
    private ArrayAdapter<Transaction> adapter;

    // Firebase
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private FirebaseUser currentUser;

    private double totalBalance = 0.0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);


        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        currentUser = mAuth.getCurrentUser();


        if (currentUser == null) {

            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }


        balanceTextView = findViewById(R.id.balanceTextView);
        addIncomeButton = findViewById(R.id.addIncomeButton);
        addExpenseButton = findViewById(R.id.addExpenseButton);
        logoutButton = findViewById(R.id.logoutButton);
        transactionsListView = findViewById(R.id.transactionsListView);


        transactionsList = new ArrayList<>();
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, transactionsList);
        transactionsListView.setAdapter(adapter);


        setupButtons();


        loadTransactionsFromFirebase();


        transactionsListView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                showTransactionOptions(position);
            }
        });
    }

    private void setupButtons() {

        addIncomeButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddTransactionDialog("income");
            }
        });


        addExpenseButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddTransactionDialog("expense");
            }
        });


        logoutButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mAuth.signOut();
                Toast.makeText(MainActivity.this, "Logged out successfully", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(MainActivity.this, LoginActivity.class));
                finish();
            }
        });
    }

    private void loadTransactionsFromFirebase() {
        if (currentUser == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = currentUser.getUid();


        db.collection("transactions")
                .whereEqualTo("userId", userId)
                .addSnapshotListener(new EventListener<QuerySnapshot>() {
                    @Override
                    public void onEvent(@Nullable QuerySnapshot snapshots, @Nullable FirebaseFirestoreException e) {
                        if (e != null) {
                            Toast.makeText(MainActivity.this, "Listen failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            return;
                        }

                        if (snapshots != null) {
                            transactionsList.clear();
                            for (QueryDocumentSnapshot doc : snapshots) {
                                Transaction transaction = doc.toObject(Transaction.class);
                                transactionsList.add(transaction);
                            }
                            adapter.notifyDataSetChanged();
                            updateBalance();


                            Toast.makeText(MainActivity.this,
                                    "📊 " + transactionsList.size() + " transactions loaded",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                });
    }

    private void showAddTransactionDialog(final String type) {

        if (currentUser == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, LoginActivity.class));
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Add " + (type.equals("income") ? "Income" : "Expense"));

        LayoutInflater inflater = getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_add_transaction, null);
        builder.setView(dialogView);

        final EditText amountEditText = dialogView.findViewById(R.id.amountEditText);
        final EditText descriptionEditText = dialogView.findViewById(R.id.descriptionEditText);

        builder.setPositiveButton("ADD", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                String amountStr = amountEditText.getText().toString().trim();
                String description = descriptionEditText.getText().toString().trim();

                if (amountStr.isEmpty() || description.isEmpty()) {
                    Toast.makeText(MainActivity.this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                    return;
                }

                try {
                    double amount = Double.parseDouble(amountStr);
                    addTransactionToFirebase(type, amount, description);
                } catch (NumberFormatException e) {
                    Toast.makeText(MainActivity.this, "Invalid amount", Toast.LENGTH_SHORT).show();
                }
            }
        });

        builder.setNegativeButton("CANCEL", null);
        builder.show();
    }

    private void addTransactionToFirebase(String type, double amount, String description) {
        if (currentUser == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = currentUser.getUid();
        String transactionId = "trans_" + System.currentTimeMillis();
        String currentDate = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());


        Map<String, Object> transactionData = new HashMap<>();
        transactionData.put("id", transactionId);
        transactionData.put("type", type);
        transactionData.put("amount", amount);
        transactionData.put("description", description);
        transactionData.put("date", currentDate);
        transactionData.put("userId", userId);


        db.collection("transactions").document(transactionId)
                .set(transactionData)
                .addOnSuccessListener(aVoid -> {

                    Transaction transaction = new Transaction(
                            transactionId, type, amount, description, currentDate, userId
                    );

                    transactionsList.add(transaction);
                    adapter.notifyDataSetChanged();
                    updateBalance();

                    Toast.makeText(MainActivity.this, "✅ Saved to Firebase!", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(MainActivity.this, "❌ Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void updateBalance() {
        totalBalance = 0.0;

        for (Transaction transaction : transactionsList) {
            if (transaction.getType().equals("income")) {
                totalBalance += transaction.getAmount();
            } else {
                totalBalance -= transaction.getAmount();
            }
        }

        balanceTextView.setText(String.format("Balance: $%.2f", totalBalance));

        if (totalBalance >= 0) {
            balanceTextView.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
        } else {
            balanceTextView.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
        }
    }

    private void showTransactionOptions(final int position) {
        String[] options = {"View Details", "Delete", "Cancel"};

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Transaction Options");
        builder.setItems(options, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                switch (which) {
                    case 0:
                        showTransactionDetails(position);
                        break;
                    case 1:
                        deleteTransactionFromFirebase(position);
                        break;

                }
            }
        });
        builder.show();
    }

    private void showTransactionDetails(int position) {
        Transaction transaction = transactionsList.get(position);

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Transaction Details");
        builder.setMessage(
                "Description: " + transaction.getDescription() + "\n" +
                        "Amount: $" + transaction.getAmount() + "\n" +
                        "Type: " + (transaction.getType().equals("income") ? "Income" : "Expense") + "\n" +
                        "Date: " + transaction.getDate()
        );
        builder.setPositiveButton("OK", null);
        builder.show();
    }

    private void deleteTransactionFromFirebase(int position) {
        Transaction transaction = transactionsList.get(position);

        db.collection("transactions").document(transaction.getId())
                .delete()
                .addOnSuccessListener(aVoid -> {
                    transactionsList.remove(position);
                    adapter.notifyDataSetChanged();
                    updateBalance();
                    Toast.makeText(MainActivity.this, "Deleted from Firebase", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(MainActivity.this, "Error deleting: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}