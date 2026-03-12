package com.example.shipeatscustomer;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.chip.Chip;
import com.google.firebase.database.FirebaseDatabase;

import java.util.List;

public class A5_MenuAdapter extends RecyclerView.Adapter<A5_MenuAdapter.MenuViewHolder> {
    private Context context;
    private List<FoodItem> menuList;
    private ActivityResultLauncher<Intent> imagePickerLauncher;

    public A5_MenuAdapter(Context context, List<FoodItem> menuList, ActivityResultLauncher<Intent> launcher) {
        this.context = context;
        this.menuList = menuList;
        this.imagePickerLauncher = launcher;
    }

    @NonNull
    @Override
    public MenuViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.admin_it_menuitem, parent, false);
        return new MenuViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MenuViewHolder holder, int position) {
        FoodItem item = menuList.get(position);
        holder.tvName.setText(item.getName());
        holder.tvPrice.setText("RM " + String.format("%.2f", item.getPrice()));
        
        // Show category dynamically
        if (item.getCategory() != null) {
            holder.tvCategory.setText("Category: " + item.getCategory());
        } else {
            holder.tvCategory.setText("Category: N/A");
        }
        
        // Use a flag to prevent triggering the listener when setting initial state
        holder.swPublish.setOnCheckedChangeListener(null);
        holder.swPublish.setChecked(item.isPublished());

        // Update status chip logic
        String status = item.getStatus() != null ? item.getStatus() : "Available";
        holder.chipStatus.setText(status);

        if ("Sold Out".equalsIgnoreCase(status)) {
            holder.chipStatus.setChipBackgroundColor(ColorStateList.valueOf(Color.parseColor("#DC2626"))); // Red
        } else if ("Low Stock".equalsIgnoreCase(status)) {
            holder.chipStatus.setChipBackgroundColor(ColorStateList.valueOf(Color.parseColor("#F59E0B"))); // Orange
        } else {
            holder.chipStatus.setChipBackgroundColor(ColorStateList.valueOf(Color.parseColor("#16A34A"))); // Green
        }

        // Fix: Always use Glide with a placeholder to prevent image leakage from recycled views
        Glide.with(context)
                .load(item.getImageUrl())
                .placeholder(R.drawable.no_image_available)
                .error(R.drawable.no_image_available)
                .into(holder.imgFood);

        // Handle Publish Toggle
        holder.swPublish.setOnCheckedChangeListener((buttonView, isChecked) -> {
            item.setPublished(isChecked);
            FirebaseDatabase.getInstance().getReference("menu_items")
                    .child(item.getId()).child("published").setValue(isChecked);
        });

        // NOTE: The click listener to open the Edit Dialog has been removed from this Management screen
        // to prevent accidental edits while toggling publish status. Editing should be done in Inventory.
        holder.itemView.setOnClickListener(null);

        // Handle Remove from Menu Flow
        holder.btnRemove.setOnClickListener(v -> {
            FirebaseDatabase.getInstance().getReference("menu_items")
                    .child(item.getId()).removeValue()
                    .addOnSuccessListener(aVoid -> Toast.makeText(context, "Removed from menu", Toast.LENGTH_SHORT).show());
        });
    }

    @Override
    public int getItemCount() { return menuList.size(); }

    public static class MenuViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvPrice, tvCategory;
        Button btnRemove;
        ImageView imgFood;
        SwitchCompat swPublish;
        Chip chipStatus;
        public MenuViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvFoodName);
            tvPrice = itemView.findViewById(R.id.tvPrice);
            tvCategory = itemView.findViewById(R.id.tvCategory);
            btnRemove = itemView.findViewById(R.id.btnRemove);
            imgFood = itemView.findViewById(R.id.imgFood);
            swPublish = itemView.findViewById(R.id.swPublish);
            chipStatus = itemView.findViewById(R.id.chipStatus);
        }
    }
}
