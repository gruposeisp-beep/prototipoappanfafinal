package com.example.anfaapp

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.anfaapp.model.LeagueTable
import com.example.anfaapp.model.Ticket
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.wallet.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

class TicketPurchaseActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var futureTablesDatabase: DatabaseReference
    private lateinit var ticketsDatabase: DatabaseReference
    private lateinit var btnChooseMatch: Button
    private lateinit var tvSelectedMatch: TextView
    private val futureTablesList = mutableListOf<LeagueTable>()
    private var selectedTable: LeagueTable? = null
    private lateinit var paymentsClient: PaymentsClient
    private lateinit var googlePayButtonContainer: FrameLayout
    private val ticketPriceMicros = 1000L
    private val LOAD_PAYMENT_DATA_REQUEST_CODE = 991

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ticket_purchase)
        supportActionBar?.title = "Venta de Entradas"

        auth = FirebaseAuth.getInstance()
        futureTablesDatabase = FirebaseDatabase.getInstance().getReference("futureTables")
        ticketsDatabase = FirebaseDatabase.getInstance().getReference("tickets")

        tvSelectedMatch = findViewById(R.id.tvSelectedMatch)
        btnChooseMatch = findViewById(R.id.btnChooseMatch)
        googlePayButtonContainer = findViewById(R.id.googlePayButtonContainer)

        paymentsClient = PaymentsUtil.createPaymentsClient(this)

        fetchFutureTables()

        btnChooseMatch.setOnClickListener {
            showFutureTablesDialog()
        }

        checkIsReadyToPay()
    }

    private fun checkIsReadyToPay() {
        val isReadyToPayRequest = PaymentsUtil.isReadyToPayRequest()

        val task = paymentsClient.isReadyToPay(isReadyToPayRequest)
        task.addOnCompleteListener { completedTask ->
            try {
                if (completedTask.getResult(ApiException::class.java)) {
                    val googlePayButton = layoutInflater.inflate(R.layout.google_pay_button, googlePayButtonContainer, false)
                    googlePayButton.setOnClickListener { requestPayment() }
                    googlePayButtonContainer.addView(googlePayButton)
                }
            } catch (exception: ApiException) {
            }
        }
    }

    private fun requestPayment() {
        if (selectedTable == null) {
            Toast.makeText(this, "Por favor, elige un partido primero", Toast.LENGTH_SHORT).show()
            return
        }

        val paymentDataRequestJson = PaymentsUtil.getPaymentDataRequest(ticketPriceMicros)
        val request = PaymentDataRequest.fromJson(paymentDataRequestJson.toString())

        AutoResolveHelper.resolveTask(
            paymentsClient.loadPaymentData(request),
            this,
            LOAD_PAYMENT_DATA_REQUEST_CODE
        )
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            LOAD_PAYMENT_DATA_REQUEST_CODE -> {
                when (resultCode) {
                    Activity.RESULT_OK -> {
                        data?.let { intent ->
                            PaymentData.getFromIntent(intent)?.let {
                                Toast.makeText(this, "Pago procesado con éxito", Toast.LENGTH_LONG).show()
                                generateAndSaveTicket()
                            }
                        }
                    }
                    Activity.RESULT_CANCELED -> {
                        Toast.makeText(this, "Pago cancelado", Toast.LENGTH_SHORT).show()
                    }
                    AutoResolveHelper.RESULT_ERROR -> {
                        val status = AutoResolveHelper.getStatusFromIntent(data)
                        Toast.makeText(this, "Error en el pago: ${status?.statusMessage}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }


    private fun fetchFutureTables() {
        futureTablesDatabase.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                futureTablesList.clear()
                snapshot.children.forEach { tableSnapshot ->
                    val table = tableSnapshot.getValue(LeagueTable::class.java)
                    if (table != null) {
                        futureTablesList.add(table)
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@TicketPurchaseActivity, "Error al cargar partidos: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun showFutureTablesDialog() {
        if (futureTablesList.isEmpty()) {
            Toast.makeText(this, "No hay partidos futuros disponibles.", Toast.LENGTH_SHORT).show()
            return
        }

        val tableTitles = futureTablesList.map { it.title }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Elige un Partido")
            .setItems(tableTitles) { dialog, which ->
                selectedTable = futureTablesList[which]
                tvSelectedMatch.text = selectedTable!!.title
                tvSelectedMatch.setTextColor(resources.getColor(android.R.color.black, null))
                googlePayButtonContainer.visibility = View.VISIBLE
                dialog.dismiss()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun generateAndSaveTicket() {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "Error: Debes iniciar sesión para comprar.", Toast.LENGTH_LONG).show()
            return
        }
        val userId = currentUser.uid

        val ticketId = ticketsDatabase.child(userId).push().key
        if (ticketId == null) {
            Toast.makeText(this, "Error al generar el ID del ticket.", Toast.LENGTH_SHORT).show()
            return
        }

        val ticketCode = (100000..999999).random().toString()
        val tableTitle = selectedTable?.title ?: "Título no disponible"

        val newTicket = Ticket(
            id = ticketId,
            matchTitle = tableTitle,
            code = ticketCode,
            userId = userId
        )

        ticketsDatabase.child(userId).child(ticketId).setValue(newTicket)
            .addOnSuccessListener {
                showSuccessDialog(ticketCode)
                resetSelection()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al generar el ticket: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun showSuccessDialog(ticketCode: String) {
        AlertDialog.Builder(this)
            .setTitle("¡Compra Exitosa!")
            .setMessage("Tu ticket ha sido generado y asociado a tu cuenta.\n\nCódigo de Ticket: $ticketCode")
            .setPositiveButton("Aceptar") { dialog, _ ->
                dialog.dismiss()
            }
            .setCancelable(false)
            .show()
    }

    private fun resetSelection() {
        selectedTable = null
        tvSelectedMatch.text = "Ningún partido seleccionado"
        tvSelectedMatch.setTextColor(resources.getColor(android.R.color.darker_gray, null))
        googlePayButtonContainer.visibility = View.GONE
    }
}


