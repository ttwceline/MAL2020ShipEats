package com.example.shipeatscustomer;

import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.List;
import java.util.Locale;

public class C7_Shopping_Cart extends AppCompatActivity {

    private LinearLayout cartItemsContainer;
    private TextView subtotalTv, taxTv, feeTv, totalTv, closingTimeTv;
    private double platformFee = 1.00;
    private MaterialButton continueToPaymentButton;
    private SwitchMaterial preOrderSwitch;
    private EditText pickupTimeInput;

    private DatabaseReference adminRef;
    private String sHour = "00", sMin = "00", eHour = "23", eMin = "59";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_c7_shopping_cart);

        // 1. Initialize Firebase
        adminRef = FirebaseDatabase.getInstance().getReference("admin_profile");

        // 2. Initialize Views
        ImageView back_button = findViewById(R.id.back_button);
        preOrderSwitch = findViewById(R.id.pre_order);
        LinearLayout preOrderSection = findViewById(R.id.enable_pre_order);
        pickupTimeInput = findViewById(R.id.pickup_time_input);
        closingTimeTv = findViewById(R.id.closing_time);
        cartItemsContainer = findViewById(R.id.shopping_cart_items);
        continueToPaymentButton = findViewById(R.id.continue_to_payment_button);

        subtotalTv = findViewById(R.id.subtotal);
        taxTv = findViewById(R.id.service_tax);
        feeTv = findViewById(R.id.platform_fee);
        totalTv = findViewById(R.id.total_price);

        // 3. Fixed Back Button Logic
        if (back_button != null) {
            back_button.setOnClickListener(v -> finish());
        }

        // 4. Fetch Business Hours for Pre-order validation
        loadAdminHours();

        // 5. Setup Time Picker
        if (pickupTimeInput != null) {
            pickupTimeInput.setFocusable(false);
            pickupTimeInput.setOnClickListener(v -> {
                new TimePickerDialog(this, (view, h, m) -> {
                    String time = String.format(Locale.getDefault(), "%02d:%02d", h, m);
                    pickupTimeInput.setText(time);
                }, Integer.parseInt(sHour), Integer.parseInt(sMin), true).show();
            });
        }

        // 6. Pre-order Toggle logic
        if (preOrderSwitch != null) {
            preOrderSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (preOrderSection != null) {
                    preOrderSection.setVisibility(isChecked ? View.VISIBLE : View.GONE);
                }
            });
        }

        // 7. Navigation to Payment (C15)
        if (continueToPaymentButton != null) {
            continueToPaymentButton.setOnClickListener(v -> {
                String pickupTime = "Immediate"; // Default

                if (preOrderSwitch != null && preOrderSwitch.isChecked()) {
                    pickupTime = pickupTimeInput.getText().toString().trim();
                    if (pickupTime.isEmpty()) {
                        Toast.makeText(this, "Please select a pick-up time", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (!isWithinBusinessHours(pickupTime)) {
                        Toast.makeText(this, "Store is closed. Hours: " + sHour + ":" + sMin + " - " + eHour + ":" + eMin, Toast.LENGTH_LONG).show();
                        return;
                    }
                }

                // Calculate subtotal to pass to C15
                double subtotal = 0;
                for (CartItem item : CartManager.getInstance().getCartItems()) {
                    subtotal += item.getFoodItem().getPrice() * item.getQuantity();
                }

                // DIRECT REDIRECT TO C15_Payment_Process
                Intent intent = new Intent(this, C15_Payment_Process.class);
                intent.putExtra("PICKUP_TIME", pickupTime);
                intent.putExtra("SUBTOTAL", subtotal);
                startActivity(intent);
            });
        }

        // 8. Load initial cart
        loadCartItems();
    }

    private void loadAdminHours() {
        adminRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    AdminProfile profile = snapshot.getValue(AdminProfile.class);
                    if (profile != null) {
                        sHour = profile.startHour != null ? profile.startHour : "00";
                        sMin = profile.startMinute != null ? profile.startMinute : "00";
                        eHour = profile.endHour != null ? profile.endHour : "23";
                        eMin = profile.endMinute != null ? profile.endMinute : "59";

                        if (closingTimeTv != null) {
                            closingTimeTv.setText(eHour + ":" + eMin);
                        }
                    }
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private boolean isWithinBusinessHours(String pickedTime) {
        try {
            String[] parts = pickedTime.split(":");
            int ph = Integer.parseInt(parts[0]);
            int pm = Integer.parseInt(parts[1]);

            int start = Integer.parseInt(sHour) * 60 + Integer.parseInt(sMin);
            int end = Integer.parseInt(eHour) * 60 + Integer.parseInt(eMin);
            int picked = ph * 60 + pm;

            return picked >= start && picked <= end;
        } catch (Exception e) {
            return false;
        }
    }

    private void loadCartItems() {
        cartItemsContainer.removeAllViews();
        List<CartItem> items = CartManager.getInstance().getCartItems();

        if (items.isEmpty()) {
            checkCartEmpty();
            return;
        }

        for (CartItem item : items) {
            View itemView = LayoutInflater.from(this).inflate(R.layout.shopping_cart_items_layout, cartItemsContainer, false);

            TextView name = itemView.findViewById(R.id.item_name);
            TextView price = itemView.findViewById(R.id.item_price);
            TextView counter = itemView.findViewById(R.id.food_counter);
            ImageView image = itemView.findViewById(R.id.item_image);
            ImageView plus = itemView.findViewById(R.id.plus_button);
            ImageView minus = itemView.findViewById(R.id.minus_button);
            MaterialButton btnRemove = itemView.findViewById(R.id.btn_remove);

            FoodItem food = item.getFoodItem();
            if (name != null) name.setText(food.getName());
            if (price != null) price.setText("RM " + String.format(Locale.getDefault(), "%.2f", food.getPrice() * item.getQuantity()));
            if (counter != null) counter.setText(String.valueOf(item.getQuantity()));
            if (image != null) Glide.with(this).load(food.getImageUrl()).placeholder(R.drawable.no_image_available).into(image);

            if (plus != null) {
                plus.setOnClickListener(v -> {
                    if (item.getQuantity() < 10) {
                        item.setQuantity(item.getQuantity() + 1);
                        updateItemUI(item, counter, price);
                        calculateTotal();
                    } else {
                        Toast.makeText(this, "Maximum quantity per item is 10", Toast.LENGTH_SHORT).show();
                    }
                });
            }

            if (minus != null) {
                minus.setOnClickListener(v -> {
                    if (item.getQuantity() > 1) {
                        item.setQuantity(item.getQuantity() - 1);
                        updateItemUI(item, counter, price);
                    } else {
                        CartManager.getInstance().getCartItems().remove(item);
                        cartItemsContainer.removeView(itemView);
                        checkCartEmpty();
                    }
                    calculateTotal();
                });
            }

            if (btnRemove != null) {
                btnRemove.setOnClickListener(v -> {
                    CartManager.getInstance().getCartItems().remove(item);
                    cartItemsContainer.removeView(itemView);
                    calculateTotal();
                    checkCartEmpty();
                });
            }

            cartItemsContainer.addView(itemView);
        }

        calculateTotal();
        checkCartEmpty();
    }

    private void updateItemUI(CartItem item, TextView counter, TextView price) {
        if (counter != null) counter.setText(String.valueOf(item.getQuantity()));
        if (price != null) price.setText("RM " + String.format(Locale.getDefault(), "%.2f", item.getFoodItem().getPrice() * item.getQuantity()));
    }

    private void calculateTotal() {
        double subtotal = 0;
        for (CartItem item : CartManager.getInstance().getCartItems()) {
            subtotal += item.getFoodItem().getPrice() * item.getQuantity();
        }

        double tax = subtotal * 0.06; // 6% Service Tax
        double total = subtotal + tax + platformFee;

        if (subtotalTv != null) subtotalTv.setText("RM " + String.format(Locale.getDefault(), "%.2f", subtotal));
        if (taxTv != null) taxTv.setText("RM " + String.format(Locale.getDefault(), "%.2f", tax));
        if (feeTv != null) feeTv.setText("RM " + String.format(Locale.getDefault(), "%.2f", platformFee));
        if (totalTv != null) totalTv.setText("RM " + String.format(Locale.getDefault(), "%.2f", total));
    }

    private void checkCartEmpty() {
        TextView emptyMessage = findViewById(R.id.empty_cart_message);
        LinearLayout preOrderContainer = findViewById(R.id.pre_order_container);
        LinearLayout summaryContainer = findViewById(R.id.checkout_summary_container);

        boolean isEmpty = CartManager.getInstance().getCartItems().isEmpty();

        if (emptyMessage != null) emptyMessage.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        if (preOrderContainer != null) preOrderContainer.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        if (summaryContainer != null) summaryContainer.setVisibility(isEmpty ? View.GONE : View.VISIBLE);

        if (continueToPaymentButton != null) {
            if (isEmpty) {
                continueToPaymentButton.setEnabled(false);
                continueToPaymentButton.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#c7c7c7")));
            } else {
                continueToPaymentButton.setEnabled(true);
                continueToPaymentButton.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#E69303")));
            }
        }
    }
}