package com.example.shipeatscustomer;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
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

public class C4_Food_Details extends AppCompatActivity {

    private String foodId;
    private FoodItem currentFood;
    private int quantity = 1;

    private ImageView foodImage;
    private TextView tvName, tvPrice, tvQuantity, tvDescription, tvCounter;
    private EditText etSpecialInstructions;
    private SwitchMaterial swCutlery;

    private MaterialButton btnAddToCart;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_c4_food_details);

        foodId = getIntent().getStringExtra("FOOD_ID");

        // Initialize Views
        foodImage = findViewById(R.id.detail_food_image);
        tvName = findViewById(R.id.food_name);
        tvPrice = findViewById(R.id.food_price);
        tvQuantity = findViewById(R.id.food_quantity);
        tvDescription = findViewById(R.id.food_description);
        tvCounter = findViewById(R.id.food_counter);
        etSpecialInstructions = findViewById(R.id.special_instructions_input);
        swCutlery = findViewById(R.id.want_cutlery);


        ImageView btnPlus = findViewById(R.id.plus_button);
        ImageView btnMinus = findViewById(R.id.minus_button);
        btnAddToCart = findViewById(R.id.add_to_cart_button);
        ImageView btnClose = findViewById(R.id.close_food_details);

        if (btnClose != null) {
            btnClose.setOnClickListener(v -> finish());
        }

        // Counter Logic
        if (btnPlus != null) {
            btnPlus.setOnClickListener(v -> {
                if (quantity < 10) {
                    quantity++;
                    tvCounter.setText(String.valueOf(quantity));
                } else {
                    Toast.makeText(this, "Maximum quantity per item is 10", Toast.LENGTH_SHORT).show();
                }
            });
        }

        if (btnMinus != null) {
            btnMinus.setOnClickListener(v -> {
                if (quantity > 1) {
                    quantity--;
                    tvCounter.setText(String.valueOf(quantity));
                }
            });
        }

        if (foodId != null) {
            loadFoodDetails();
        }

        if (btnAddToCart != null) {
            btnAddToCart.setOnClickListener(v -> {
                if (currentFood != null) {
                    if (currentFood.getQuantity() <= 0) {
                        Toast.makeText(this, "Sorry, this item is sold out", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String instructions = etSpecialInstructions.getText().toString().trim();
                    boolean wantCutlery = swCutlery.isChecked();
                    
                    CartManager.getInstance().addToCart(currentFood, quantity, instructions, wantCutlery);
                    Toast.makeText(this, "Added to cart", Toast.LENGTH_SHORT).show();
                    finish();
                }
            });
        }
    }

    private void loadFoodDetails() {
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("menu_items").child(foodId);
        ref.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                currentFood = snapshot.getValue(FoodItem.class);
                if (currentFood != null) {
                    currentFood.setId(snapshot.getKey());
                    tvName.setText(currentFood.getName());
                    tvPrice.setText("RM " + String.format("%.2f", currentFood.getPrice()));
                    
                    // Show quantity and availability
                    if (tvQuantity != null) {
                        if (currentFood.getQuantity() <= 0) {
                            tvQuantity.setText("Sold Out");
                            tvQuantity.setTextColor(Color.parseColor("#DC2626")); // Red
                            if (btnAddToCart != null) {
                                btnAddToCart.setEnabled(false);
                                btnAddToCart.setText("Out of Stock");
                                btnAddToCart.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.GRAY));
                            }
                        } else if (currentFood.getQuantity() <= 3) {
                            tvQuantity.setText("Low Stock: " + currentFood.getQuantity());
                            tvQuantity.setTextColor(Color.parseColor("#F59E0B")); // Orange
                        } else {
                            tvQuantity.setText("Quantity: " + currentFood.getQuantity());
                            tvQuantity.setTextColor(Color.parseColor("#16A34A")); // Green
                        }
                    }

                    tvDescription.setText(currentFood.getDescription() != null && !currentFood.getDescription().isEmpty() ? 
                            currentFood.getDescription() : "No description available.");
                    
                    // Show/Hide Dietary Tags

                    Glide.with(C4_Food_Details.this)
                            .load(currentFood.getImageUrl())
                            .placeholder(R.drawable.no_image_available)
                            .into(foodImage);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(C4_Food_Details.this, "Error loading details", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
