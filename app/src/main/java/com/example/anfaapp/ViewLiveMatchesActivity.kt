package com.example.anfaapp

import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.anfaapp.model.Match
import com.google.firebase.database.*

class ViewLiveMatchesActivity : AppCompatActivity() {

    private lateinit var database: DatabaseReference
    private lateinit var tvTeam1: TextView
    private lateinit var tvTeam2: TextView
    private lateinit var tvScore: TextView
    private lateinit var tvTime: TextView
    private lateinit var tvLiveUpdates: TextView
    private lateinit var tvNoLiveMatch: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_view_live_matches)
        supportActionBar?.title = "Partido en Vivo"

        tvTeam1 = findViewById(R.id.tvTeam1)
        tvTeam2 = findViewById(R.id.tvTeam2)
        tvScore = findViewById(R.id.tvScore)
        tvTime = findViewById(R.id.tvTime)
        tvLiveUpdates = findViewById(R.id.tvLiveUpdates)
        tvNoLiveMatch = findViewById(R.id.tvNoLiveMatch)

        database = FirebaseDatabase.getInstance().getReference("liveMatches")

        fetchLiveMatchData()
    }

    private fun fetchLiveMatchData() {
        database.limitToFirst(1).addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.exists()) {
                    val matchSnapshot = snapshot.children.first()
                    val match = matchSnapshot.getValue(Match::class.java)

                    if (match != null) {
                        updateUI(match)
                        tvNoLiveMatch.visibility = View.GONE
                    } else {
                        showNoMatchUI()
                    }
                } else {
                    showNoMatchUI()
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@ViewLiveMatchesActivity, "Error al cargar datos: ${error.message}", Toast.LENGTH_SHORT).show()
                showNoMatchUI()
            }
        })
    }

    private fun updateUI(match: Match) {
        tvTeam1.text = match.team1
        tvTeam2.text = match.team2
        tvScore.text = "${match.score1} - ${match.score2}"
        tvTime.text = match.time

        if (match.updates.isNotEmpty()) {
            val updatesText = match.updates.values
                .sortedByDescending { it.timestamp }
                .joinToString("\n") { "• ${it.text}" }

            tvLiveUpdates.text = updatesText
            tvLiveUpdates.visibility = View.VISIBLE
        } else {
            tvLiveUpdates.text = "Aún no hay actualizaciones para este partido."
            tvLiveUpdates.visibility = View.VISIBLE
        }
    }

    private fun showNoMatchUI() {
        tvNoLiveMatch.visibility = View.VISIBLE
        tvTeam1.text = ""
        tvTeam2.text = ""
        tvScore.text = ""
        tvTime.text = ""
        tvLiveUpdates.visibility = View.GONE
    }
}

