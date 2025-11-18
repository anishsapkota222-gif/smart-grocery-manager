package com.anish.smartgrocerymanager

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var groceryAdapter: GroceryAdapter
    private val groceryList = mutableListOf<GroceryItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        // Check if user is logged in
        if (auth.currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        val itemNameEditText = findViewById<EditText>(R.id.itemNameEditText)
        val quantityEditText = findViewById<EditText>(R.id.quantityEditText)
        val categoryEditText = findViewById<EditText>(R.id.categoryEditText)
        val addItemButton = findViewById<Button>(R.id.addItemButton)
        val logoutButton = findViewById<Button>(R.id.logoutButton)
        val recyclerView = findViewById<RecyclerView>(R.id.groceryRecyclerView)

        // Setup RecyclerView
        groceryAdapter = GroceryAdapter(groceryList)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = groceryAdapter

        // Load existing items
        loadGroceryItems()

        addItemButton.setOnClickListener {
            val name = itemNameEditText.text.toString().trim()
            val quantity = quantityEditText.text.toString().trim()
            val category = categoryEditText.text.toString().trim()

            if (name.isEmpty() || quantity.isEmpty() || category.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            addGroceryItem(name, quantity, category)

            // Clear fields
            itemNameEditText.text?.clear()
            quantityEditText.text?.clear()
            categoryEditText.text?.clear()
        }

        logoutButton.setOnClickListener {
            auth.signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun addGroceryItem(name: String, quantity: String, category: String) {
        val userId = auth.currentUser?.uid ?: return

        val item = hashMapOf(
            "name" to name,
            "quantity" to quantity,
            "category" to category,
            "userId" to userId
        )

        db.collection("groceries")
            .add(item)
            .addOnSuccessListener { documentReference ->
                Toast.makeText(this, "Item added!", Toast.LENGTH_SHORT).show()
                loadGroceryItems()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error adding item: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun loadGroceryItems() {
        val userId = auth.currentUser?.uid ?: return

        db.collection("groceries")
            .whereEqualTo("userId", userId)
            .get()
            .addOnSuccessListener { documents ->
                groceryList.clear()
                for (document in documents) {
                    val item = GroceryItem(
                        id = document.id,
                        name = document.getString("name") ?: "",
                        quantity = document.getString("quantity") ?: "",
                        category = document.getString("category") ?: "",
                        userId = document.getString("userId") ?: ""
                    )
                    groceryList.add(item)
                }
                groceryAdapter.notifyDataSetChanged()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error loading items: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}

// RecyclerView Adapter
class GroceryAdapter(private val items: List<GroceryItem>) :
    RecyclerView.Adapter<GroceryAdapter.GroceryViewHolder>() {

    class GroceryViewHolder(view: android.view.View) : RecyclerView.ViewHolder(view) {
        val itemName: TextView = view.findViewById(R.id.itemNameTextView)
        val quantity: TextView = view.findViewById(R.id.quantityTextView)
        val category: TextView = view.findViewById(R.id.categoryTextView)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GroceryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_grocery, parent, false)
        return GroceryViewHolder(view)
    }

    override fun onBindViewHolder(holder: GroceryViewHolder, position: Int) {
        val item = items[position]
        holder.itemName.text = item.name
        holder.quantity.text = "Quantity: ${item.quantity}"
        holder.category.text = "Category: ${item.category}"
    }

    override fun getItemCount() = items.size
}