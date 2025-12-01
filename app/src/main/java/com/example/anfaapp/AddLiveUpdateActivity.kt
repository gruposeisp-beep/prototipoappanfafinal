package com.example.anfaapp

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.anfaapp.model.LiveUpdate
import com.example.anfaapp.model.Match
import com.google.firebase.database.*

class AddLiveUpdateActivity : AppCompatActivity() {

    private lateinit var spinnerLiveMatches: Spinner
    private lateinit var etLiveUpdateText: EditText
    private lateinit var btnAddUpdate: Button

    private lateinit var database: DatabaseReference
    private val liveMatches = mutableListOf<Match>()
    private val matchDisplayList = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_live_update)
        supportActionBar?.title = "Añadir Minuto a Minuto"

        spinnerLiveMatches = findViewById(R.id.spinnerLiveMatches)
        etLiveUpdateText = findViewById(R.id.etLiveUpdateText)
        btnAddUpdate = findViewById(R.id.btnAddUpdate)

        database = FirebaseDatabase.getInstance().getReference("liveMatches")

        fetchLiveMatchesForSpinner()

        btnAddUpdate.setOnClickListener {
            addUpdateToMatch()
        }
    }

    private fun fetchLiveMatchesForSpinner() {
        database.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                liveMatches.clear()
                matchDisplayList.clear()

                snapshot.children.forEach { matchSnapshot ->
                    val match = matchSnapshot.getValue(Match::class.java)
                    if (match != null) {
                        liveMatches.add(match)
                        matchDisplayList.add("${match.team1} vs ${match.team2}")
                    }
                }

                val adapter = ArrayAdapter(this@AddLiveUpdateActivity, android.R.layout.simple_spinner_item, matchDisplayList)
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                spinnerLiveMatches.adapter = adapter

                if (liveMatches.isEmpty()) {
                    Toast.makeText(this@AddLiveUpdateActivity, "No hay partidos en vivo para actualizar", Toast.LENGTH_LONG).show()
                    btnAddUpdate.isEnabled = false
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@AddLiveUpdateActivity, "Error al cargar partidos: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun addUpdateToMatch() {
        val selectedMatchPosition = spinnerLiveMatches.selectedItemPosition
        if (selectedMatchPosition < 0 || selectedMatchPosition >= liveMatches.size) {
            Toast.makeText(this, "Por favor, selecciona un partido válido", Toast.LENGTH_SHORT).show()
            return
        }
        val updateText = etLiveUpdateText.text.toString().trim()
        if (updateText.isEmpty()) {
            Toast.makeText(this, "La actualización no puede estar vacía", Toast.LENGTH_SHORT).show()
            return
        }

        val selectedMatch = liveMatches[selectedMatchPosition]
        val matchUpdatesRef = database.child(selectedMatch.id).child("updates")

        val updateId = matchUpdatesRef.push().key ?: ""

        val newUpdate = LiveUpdate(
            id = updateId,
            text = updateText,
            timestamp = System.currentTimeMillis()
        )

        matchUpdatesRef.child(updateId).setValue(newUpdate)
            .addOnSuccessListener {
                Toast.makeText(this, "¡Minuto a minuto publicado!", Toast.LENGTH_SHORT).show()
                etLiveUpdateText.text.clear()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al publicar: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
