package com.example.shipeatscustomer;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class C6_History_Details_Page extends AppCompatActivity {

    private String orderId;
    private DatabaseReference orderRef;
    
    private TextView tvOrderNum, tvOrderDate, tvSubtotal, tvTax, tvFee, tvTotal, tvPaymentStatus, tvTransactionType, tvPickupStatus;
    private LinearLayout itemListContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_c6_history_details_page);
        
        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        orderId = getIntent().getStringExtra("ORDER_ID");
        
        // Initialize Views
        ImageView backButton = findViewById(R.id.back_button);
        tvOrderNum = findViewById(R.id.order_num);
        tvOrderDate = findViewById(R.id.order_date);
        tvSubtotal = findViewById(R.id.sub_total);
        tvTax = findViewById(R.id.service_tax);
        tvFee = findViewById(R.id.platform_fee);
        tvTotal = findViewById(R.id.total_cost);
        tvPaymentStatus = findViewById(R.id.payment_status);
        tvTransactionType = findViewById(R.id.transaction_type);
        tvPickupStatus = findViewById(R.id.pickup_status);
        itemListContainer = findViewById(R.id.order_item_list);

        if (backButton != null) {
            backButton.setOnClickListener(v -> finish());
        }

        setupBottomNav();

        if (orderId != null) {
            orderRef = FirebaseDatabase.getInstance().getReference("Orders").child(orderId);
            loadOrderDetails();
        } else {
            Toast.makeText(this, "Order ID not found", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void loadOrderDetails() {
        orderRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                AdminOrderModel order = snapshot.getValue(AdminOrderModel.class);
                if (order != null) {
                    String orderIdFromDb = order.orderId != null ? order.orderId : orderId;
                    String displayId = orderIdFromDb.length() > 8 ? orderIdFromDb.substring(orderIdFromDb.length() - 8).toUpperCase() : orderIdFromDb;
                    tvOrderNum.setText("#" + displayId);
                    tvOrderDate.setText(order.date != null ? order.date : "N/A"); 
                    tvTotal.setText(order.totalPrice);
                    tvPickupStatus.setText(order.status);
                    tvTransactionType.setText(order.paymentMethod != null ? order.paymentMethod : "N/A");

                    // Parse total to calculate breakdown (reversing the logic from C11_Payment_Method)
                    try {
                        String priceStr = order.totalPrice.replace("RM", "").replace(" ", "").trim();
                        double total = Double.parseDouble(priceStr);
                        double subtotal = (total - 1.00) / 1.06;
                        double tax = subtotal * 0.06;
                        double fee = 1.00;

                        tvSubtotal.setText(String.format("RM %.2f", subtotal));
                        tvTax.setText(String.format("RM %.2f", tax));
                        tvFee.setText(String.format("RM %.2f", fee));
                    } catch (Exception e) {
                        tvSubtotal.setText("N/A");
                        tvTax.setText("N/A");
                        tvFee.setText("N/A");
                    }

                    // Status and Payment logic
                    if ("Completed".equalsIgnoreCase(order.status)) {
                        tvPickupStatus.setText("Success");
                        tvPickupStatus.setTextColor(Color.parseColor("#16A34A")); // Green
                        tvPaymentStatus.setText("PAID");
                        tvPaymentStatus.setTextColor(Color.parseColor("#16A34A"));
                    } else if ("Cancelled".equalsIgnoreCase(order.status)) {
                        tvPickupStatus.setText("Cancelled");
                        tvPickupStatus.setTextColor(Color.RED);
                        tvPaymentStatus.setText("REFUNDED");
                        tvPaymentStatus.setTextColor(Color.GRAY);
                    } else {
                        tvPickupStatus.setTextColor(Color.parseColor("#E69303")); // Orange
                        tvPaymentStatus.setText("PAID");
                        tvPaymentStatus.setTextColor(Color.parseColor("#16A34A"));
                    }

                    // Items display logic - parsing the structured string
                    itemListContainer.removeAllViews();
                    if (order.items != null) {
                        String[] itemsArray = order.items.split("\n\n");
                        for (String itemBlock : itemsArray) {
                            if (itemBlock.trim().isEmpty()) continue;
                            
                            View row = LayoutInflater.from(C6_History_Details_Page.this)
                                    .inflate(R.layout.history_item_row, itemListContainer, false);
                            
                            TextView nameTv = row.findViewById(R.id.tvItemName);
                            TextView qtyTv = row.findViewById(R.id.tvItemQty);
                            TextView noteTv = row.findViewById(R.id.tvSpecialInstructions);
                            
                            // Splitting "Name xQty"
                            String[] lines = itemBlock.split("\n");
                            String firstLine = lines[0];
                            int xIndex = firstLine.lastIndexOf(" x");
                            
                            if (xIndex != -1) {
                                nameTv.setText(firstLine.substring(0, xIndex).trim());
                                qtyTv.setText("x " + firstLine.substring(xIndex + 2).trim());
                            } else {
                                nameTv.setText(firstLine.trim());
                            }

                            // Handling Notes
                            StringBuilder notes = new StringBuilder();
                            for (int i = 1; i < lines.length; i++) {
                                notes.append(lines[i].trim()).append(" ");
                            }
                            if (notes.length() > 0) {
                                noteTv.setVisibility(View.VISIBLE);
                                noteTv.setText(notes.toString().trim());
                            }

                            itemListContainer.addView(row);
                        }
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(C6_History_Details_Page.this, "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupBottomNav() {
        View menuNav = findViewById(R.id.menu_nav);
        View historyNav = findViewById(R.id.history_nav);
        View settingsNav = findViewById(R.id.settings_nav);

        if (menuNav != null) {
            menuNav.setOnClickListener(v -> {
                Intent intent = new Intent(this, C3_Menu_Page.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                startActivity(intent);
            });
        }

        if (historyNav != null) {
            historyNav.setOnClickListener(v -> finish());
        }

        if (settingsNav != null) {
            settingsNav.setOnClickListener(v -> {
                Intent intent = new Intent(this, C13_Settings_Page.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                startActivity(intent);
            });
        }
    }
}
