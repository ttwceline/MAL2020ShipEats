package com.example.shipeatscustomer;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class C3_Menu_Page extends AppCompatActivity {

    private LinearLayout foodCardContainer;
    private TextView noMenuText;
    private DatabaseReference menuRef = FirebaseDatabase.getInstance().getReference("menu_items");
    private List<FoodItem> fullMenuList = new ArrayList<>();
    private DrawerLayout drawerLayout;

    // Filter Views
    private CheckBox cbQty, cbPricing;
    private EditText etMinPrice, etMaxPrice;
    private CheckBox cbMain, cbSides, cbDrinks, cbDessert;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_c3_menu_page);

        foodCardContainer = findViewById(R.id.food_card_container);
        noMenuText = findViewById(R.id.no_menu_text);
        drawerLayout = findViewById(R.id.drawer_layout);

        ImageView menu_icon = findViewById(R.id.menu_icon);
        TextView menu_text = findViewById(R.id.menu_text);
        LinearLayout history_nav = findViewById(R.id.history_nav);
        LinearLayout settings_nav = findViewById(R.id.settings_nav);
        ImageView shopping_cart = findViewById(R.id.shopping_cart_icon);
        ImageView notification = findViewById(R.id.notification_icon);
        LinearLayout filter_icon = findViewById(R.id.filter_icon);
        
        View filterView = findViewById(R.id.filter_drawer_container);
        TextView close_tab_button = filterView.findViewById(R.id.close_tab_button);
        com.google.android.material.search.SearchBar searchBar = findViewById(R.id.search_bar);

        // Initialize Filter Components
        cbQty = filterView.findViewById(R.id.quantity_checkbox);
        cbPricing = filterView.findViewById(R.id.pricing_checkbox);
        etMinPrice = filterView.findViewById(R.id.min_price);
        etMaxPrice = filterView.findViewById(R.id.max_price);
        cbMain = filterView.findViewById(R.id.main_checkbox);
        cbSides = filterView.findViewById(R.id.sides_checkbox);
        cbDrinks = filterView.findViewById(R.id.drinks_checkbox);
        cbDessert = filterView.findViewById(R.id.dessert_checkbox);
        MaterialButton btnApply = filterView.findViewById(R.id.apply_button);
        MaterialButton btnClear = filterView.findViewById(R.id.clear_button);

        // Make "Sort by" checkboxes mutually exclusive
        cbQty.setOnClickListener(v -> {
            cbPricing.setChecked(false);
        });
        cbPricing.setOnClickListener(v -> {
            cbQty.setChecked(false);
        });

        if (filter_icon != null) {
            filter_icon.setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));
        }

        if (close_tab_button != null) {
            close_tab_button.setOnClickListener(v -> drawerLayout.closeDrawer(GravityCompat.START));
        }

        btnApply.setOnClickListener(v -> {
            applyFilters();
            drawerLayout.closeDrawer(GravityCompat.START);
        });

        btnClear.setOnClickListener(v -> {
            clearFilters();
            applyFilters();
        });

        if (history_nav != null) {
            history_nav.setOnClickListener(v -> startActivity(new Intent(this, C5_History_Page.class)));
        }
        
        if (settings_nav != null) {
            settings_nav.setOnClickListener(v -> startActivity(new Intent(this, C13_Settings_Page.class)));
        }

        if (shopping_cart != null) {
            shopping_cart.setOnClickListener(v -> startActivity(new Intent(this, C7_Shopping_Cart.class)));
        }

        if (searchBar != null) {
            searchBar.setOnKeyListener((v, keyCode, event) -> {
                if ((event.getAction() == android.view.KeyEvent.ACTION_DOWN) &&
                        (keyCode == android.view.KeyEvent.KEYCODE_ENTER)) {
                    String query = searchBar.getText().toString();
                    performSearch(query);
                    return true;
                }
                return false;
            });
        }

        // Initialize Menu
        loadMenuItems();

        // Footer color highlight
        if (menu_icon != null && menu_text != null) {
            int activeColor = Color.parseColor("#FFD700");
            menu_icon.setColorFilter(activeColor);
            menu_text.setTextColor(activeColor);
            menu_text.setTypeface(null, Typeface.BOLD);
        }

        ImageView notificationIcon = findViewById(R.id.notification_icon);
        if (notificationIcon != null) {
            notificationIcon.setOnClickListener(v -> {
                Intent intent = new Intent(C3_Menu_Page.this, NotificationsActivity.class);
                startActivity(intent);
            });
        }

        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            DatabaseReference notifRef = FirebaseDatabase.getInstance().getReference("notifications")
                    .child(FirebaseAuth.getInstance().getCurrentUser().getUid());
            notifRef.orderByChild("read").equalTo(false).addValueEventListener(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    long unreadCount = snapshot.getChildrenCount();
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {}
            });
        }
    }

    private void loadMenuItems() {
        menuRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                fullMenuList.clear();
                foodCardContainer.removeAllViews();
                
                for (DataSnapshot ds : snapshot.getChildren()) {
                    FoodItem item = ds.getValue(FoodItem.class);
                    if (item != null) {
                        item.setId(ds.getKey());
                        if (item.isPublished()) {
                            fullMenuList.add(item);
                            addFoodCard(item);
                        }
                    }
                }
                
                updateNoMenuText();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(C3_Menu_Page.this, "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void addFoodCard(FoodItem item) {
        View cardView = LayoutInflater.from(this).inflate(R.layout.customer_item_card_layout, foodCardContainer, false);
        
        TextView name = cardView.findViewById(R.id.item_name);
        TextView price = cardView.findViewById(R.id.item_price);
        ImageView image = cardView.findViewById(R.id.item_image);
        TextView quantity = cardView.findViewById(R.id.item_quantity);
        MaterialButton btnAddToCart = cardView.findViewById(R.id.btn_add_to_cart);

        if (name != null) name.setText(item.getName());
        if (price != null) price.setText("RM " + String.format("%.2f", item.getPrice()));

         // Show quantity and availability
        if (quantity != null) {
            if (item.getQuantity() <= 0) {
                quantity.setText("Sold Out");
                quantity.setTextColor(Color.parseColor("#DC2626")); // Red
                if (btnAddToCart != null) btnAddToCart.setEnabled(false);
            } else if (item.getQuantity() <= 3) {
                quantity.setText("Low Stock: " + item.getQuantity());
                quantity.setTextColor(Color.parseColor("#F59E0B")); // Orange
            } else {
                quantity.setText("Available: " + item.getQuantity());
                quantity.setTextColor(Color.parseColor("#16A34A")); // Green
            }
        }
        
        if (image != null) Glide.with(this).load(item.getImageUrl()).placeholder(R.drawable.no_image_available).into(image);

        cardView.setOnClickListener(v -> {
            Intent intent = new Intent(this, C4_Food_Details.class);
            intent.putExtra("FOOD_ID", item.getId());
            startActivity(intent);
        });

        if (btnAddToCart != null && item.getQuantity() > 0) {
            btnAddToCart.setOnClickListener(v -> {
                CartManager.getInstance().addToCart(item, 1);
                Toast.makeText(this, item.getName() + " added to cart", Toast.LENGTH_SHORT).show();
            });
        }

        foodCardContainer.addView(cardView);
    }

    private void applyFilters() {
        foodCardContainer.removeAllViews();
        List<FoodItem> filteredList = new ArrayList<>();

        String minStr = etMinPrice.getText().toString();
        String maxStr = etMaxPrice.getText().toString();

        for (FoodItem item : fullMenuList) {
            boolean matchesCategory = (!cbMain.isChecked() && !cbSides.isChecked() && !cbDrinks.isChecked() && !cbDessert.isChecked()) ||
                    (cbMain.isChecked() && "Main Dish".equalsIgnoreCase(item.getCategory())) ||
                    (cbSides.isChecked() && "Side Dish".equalsIgnoreCase(item.getCategory())) ||
                    (cbDrinks.isChecked() && "Drink".equalsIgnoreCase(item.getCategory())) ||
                    (cbDessert.isChecked() && "Dessert".equalsIgnoreCase(item.getCategory()));

            boolean matchesRange = true;
            try {
                if (cbQty.isChecked()) {
                    if (!TextUtils.isEmpty(minStr)) {
                        if (item.getQuantity() < Double.parseDouble(minStr)) matchesRange = false;
                    }
                    if (!TextUtils.isEmpty(maxStr)) {
                        if (item.getQuantity() > Double.parseDouble(maxStr)) matchesRange = false;
                    }
                } else if (cbPricing.isChecked() || !cbQty.isChecked()) {
                    // Default to price filtering if nothing else is selected for range
                    if (!TextUtils.isEmpty(minStr)) {
                        if (item.getPrice() < Double.parseDouble(minStr)) matchesRange = false;
                    }
                    if (!TextUtils.isEmpty(maxStr)) {
                        if (item.getPrice() > Double.parseDouble(maxStr)) matchesRange = false;
                    }
                }
            } catch (NumberFormatException e) {
                // Ignore invalid input
            }

            if (matchesCategory && matchesRange) {
                filteredList.add(item);
            }
        }

        if (cbQty.isChecked()) {
            Collections.sort(filteredList, (o1, o2) -> Integer.compare(o2.getQuantity(), o1.getQuantity()));
        } else if (cbPricing.isChecked()) {
            Collections.sort(filteredList, (o1, o2) -> Double.compare(o1.getPrice(), o2.getPrice()));
        }

        for (FoodItem item : filteredList) {
            addFoodCard(item);
        }
        updateNoMenuText();
    }

    private void clearFilters() {
        cbQty.setChecked(false);
        cbPricing.setChecked(false);
        etMinPrice.setText("");
        etMaxPrice.setText("");
        cbMain.setChecked(false);
        cbSides.setChecked(false);
        cbDrinks.setChecked(false);
        cbDessert.setChecked(false);
    }

    private void performSearch(String query) {
        foodCardContainer.removeAllViews();
        for (FoodItem item : fullMenuList) {
            if (item.getName().toLowerCase().contains(query.toLowerCase())) {
                addFoodCard(item);
            }
        }
        updateNoMenuText();
    }

    private void updateNoMenuText() {
        if (foodCardContainer.getChildCount() == 0) {
            noMenuText.setVisibility(View.VISIBLE);
        } else {
            noMenuText.setVisibility(View.GONE);
        }
    }


}
