/**
 * Shows a screen for the Admin to check messages between Owners and Entrants
 */

package com.example.campsitereservationapp.ui.admin.AdminMessage

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.modifier.modifierLocalOf
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Message
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import com.example.campsitereservationapp.ui.theme.*

/**
 * Admin screen listing every message between owners and entrants, newest first. Tapping a
 * message opens the whole conversation it belongs to, read-only.
 *
 * @param onBack called when the back button is tapped.
 * @param onConvo called with the sender and receiver IDs of the tapped message, to open
 *   their conversation.
 * @param vm the screen's ViewModel; can be replaced for testing.
 */
@Composable
fun AdminMessageLogScreen(
    onBack: () -> Unit,
    onConvo: (String, String) -> Unit,
    vm: AdminMessageLogViewModel = viewModel()
){
    // the list is live (newest first), so there is no reload or refresh button
    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 15.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ){
        Row(modifier = Modifier
            .padding(15.dp)
            .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically){
            FilledTonalIconButton(
                onClick = onBack,
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center){
            Text(text = "Message Logs", fontSize = 40.sp)
        }


        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
            items(vm.messages){ message ->
                messageCard(message, onConvo, vm)
            }
        }
    }
}

/**
 * One message in the log: who sent it to whom and when. The text isn't shown; tapping the
 * card opens the whole conversation.
 *
 * @param message the message to show.
 * @param onConvo called with the message's sender and receiver IDs when the card is tapped.
 * @param vm used to label the sender and receiver with their names and roles.
 */
@Composable
fun messageCard(
    message: Message,
    onConvo: (String, String) -> Unit,
    vm: AdminMessageLogViewModel
){
    OutlinedCard(
        modifier = Modifier.fillMaxWidth().padding(5.dp),
        border = BorderStroke(2.dp, Gray500),
        onClick = {onConvo(message.senderID, message.receiverID)}
    ){
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        )
        {
            Row(
                Modifier.fillMaxWidth().padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)){
                Text(vm.label(message.senderID, message.receiverID), modifier = Modifier.fillMaxWidth(0.45f))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "To Arrow", modifier = Modifier.fillMaxWidth(0.1818f))
                Text(vm.label(message.receiverID, message.senderID), Modifier.fillMaxWidth())
            }

            Text(modifier = Modifier.fillMaxWidth().padding(5.dp), text = message.timestamp.toDate().toString())

            Text("Message: " + message.text, modifier = Modifier.padding(5.dp))

            // the message text isn't shown here; tapping opens the whole conversation
            Text(
                modifier = Modifier.fillMaxWidth().padding(5.dp),
                text = "Click to view the conversation",
                color = Gray500,
                fontSize = 14.sp
            )

            Spacer(Modifier.padding(5.dp))
        }
    }
}