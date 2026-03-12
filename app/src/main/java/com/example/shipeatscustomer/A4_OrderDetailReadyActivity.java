package com.example.shipeatscustomer;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class A4_OrderDetailReadyActivity extends AppCompatActivity {

    private TextView tvOrderNo, tvStatus, tvCustName, tvCustPhone, tvItems, tvTotal, tvPaymet, tvPaystat, tvDate, tvOrderType;
    private String orderId;
    private DatabaseReference orderRef;
    private AdminOrderModel currentOrder;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_a4_order_det_ready);

        orderId = getIntent().getStringExtra("orderId");
        if (orderId == null) {
            Toast.makeText(this, "Order ID not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        orderRef = FirebaseDatabase.getInstance().getReference("Orders").child(orderId);

        tvOrderNo = findViewById(R.id.tvOrderNoValue);
        tvStatus = findViewById(R.id.tvStatusBadge);
        tvCustName = findViewById(R.id.tvCustName);
        tvCustPhone = findViewById(R.id.tvCustPhone);
        tvItems = findViewById(R.id.tvItemName);
        tvTotal = findViewById(R.id.tvTotalValue);
        tvPaymet = findViewById(R.id.tvPaymet);
        tvPaystat = findViewById(R.id.tvPaystat);
        tvDate = findViewById(R.id.tvDateValue);
        tvOrderType = findViewById(R.id.tvOrderTypeValue);

        loadOrderDetails();

        // MARK AS COMPLETED
        View btnComplete = findViewById(R.id.btnComplete);
        if (btnComplete != null) {
            btnComplete.setOnClickListener(v -> {
                if (currentOrder == null) return;
                
                orderRef.child("status").setValue("Completed")
                        .addOnSuccessListener(aVoid -> {
                            Intent intent = new Intent(this, OrderCompletedPPActivity.class);
                            startActivity(intent);
                            finish();
                        })
                        .addOnFailureListener(e -> Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            });
        }

        View btnClose = findViewById(R.id.btnClose);
        if (btnClose != null) {
            btnClose.setOnClickListener(v -> finish());
        }
    }

    private void loadOrderDetails() {
        orderRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                currentOrder = snapshot.getValue(AdminOrderModel.class);
                if (currentOrder != null) {
                    currentOrder.orderId = orderId;
                    String displayId = orderId.length() > 8 ? orderId.substring(orderId.length() - 8).toUpperCase() : orderId;
                    if (tvOrderNo != null) tvOrderNo.setText("#" + displayId);
                    if (tvStatus != null) tvStatus.setText("Ready");
                    if (tvCustName != null) tvCustName.setText(currentOrder.customerName != null ? currentOrder.customerName : "Guest");
                    if (tvItems != null) tvItems.setText(currentOrder.items != null ? currentOrder.items : "No items");
                    if (tvTotal != null) tvTotal.setText(currentOrder.totalPrice != null ? currentOrder.totalPrice : "RM 0.00");
                    
                    if (tvPaymet != null) tvPaymet.setText(currentOrder.paymentMethod != null ? currentOrder.paymentMethod : "ONLINE");
                    if (tvPaystat != null) tvPaystat.setText("PAID");

                    if (tvDate != null) {
                        tvDate.setText(currentOrder.date != null ? currentOrder.date : "N/A");
                    }

                    if (tvOrderType != null) {
                        if (currentOrder.pickupTime != null && !currentOrder.pickupTime.isEmpty()) {
                            tvOrderType.setText("Pre-order (" + currentOrder.pickupTime + ")");
                        } else {
                            tvOrderType.setText("Pickup on spot");
                        }
                    }
                } else {
                    Toast.makeText(A4_OrderDetailReadyActivity.this, "Order details not found", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }
}
