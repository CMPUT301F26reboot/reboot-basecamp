/**
 * This file contains the composables that make up the Chat Screen
 * The screen is shared between entrants and owners, only the message color and alignment change
 */
package com.example.campsitereservationapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Message
import com.example.campsitereservationapp.ui.theme.Forest30
import com.example.campsitereservationapp.ui.theme.Gray200


/**
 * Chat screen between an owner and an entrant, newest message at the bottom.
 *
 * @param yourID the profile ID of the person using the screen; their messages show on the right.
 * @param otherID the profile ID of the other person in the chat.
 * @param onBack called when the back button is tapped.
 * @param canMessage false for the admin message log: the chat is only read (found whichever
 *   user is the owner, never created) and the send box is hidden.
 * @param vm the screen's ViewModel; can be replaced for testing.
 */
@Composable
fun MessageScreen(
    yourID: String,
    otherID: String,
    onBack: () -> Unit,
    canMessage: Boolean = true,
    vm: MessageScreenViewModel = viewModel()
){
    var listState = rememberLazyListState()

    LaunchedEffect(Unit) {
        // read-only (admin): open the existing chat without ever creating one
        if (canMessage) vm.start(yourID, otherID) else vm.viewChat(yourID, otherID)
    }

    LaunchedEffect(vm.messages.size) {
        if (vm.messages.isNotEmpty()) {
            listState.animateScrollToItem(vm.messages.lastIndex)
        }
    }

    DisposableEffect(Unit) {
        onDispose { vm.end() }
    }

    var nextText by remember {mutableStateOf("")}
    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 15.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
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

            if (canMessage) {
                Text("To ${vm.getName(otherID)}", fontSize = 24.sp)
            } else {
                // admin view: show who both people are, e.g. "Jeel (Owner)" and "Alex (Entrant)"
                Column {
                    Text(vm.label(yourID, otherID), fontSize = 20.sp)
                    Text(vm.label(otherID, yourID), fontSize = 20.sp)
                }
            }
        }


        LazyColumn(modifier = Modifier
            .fillMaxSize()
            .weight(1f),
            verticalArrangement = Arrangement.Bottom,
            state = listState
        ){
            items(vm.messages){ message ->
                // the admin sees who sent each message; owners and entrants already know
                val sender = if (canMessage) null else vm.label(message.senderID, message.receiverID)
                if(message.senderID == yourID)
                    yourMessage(message, sender)
                else
                    otherMessage(message, sender)
            }
        }
        if(canMessage){
            Row(modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.1f),
                horizontalArrangement = Arrangement.spacedBy(5.dp)){
                TextField(
                    value = nextText,
                    onValueChange = {nextText = it},
                    modifier = Modifier.fillMaxWidth(0.7f)
                )
                Button(onClick = {
                    vm.sendMessage(yourID, otherID, nextText)
                    nextText = ""
                },
                    modifier = Modifier.fillMaxWidth()
                ){
                    Text("Send")
                }
            }
        }

    }
}

/**
 * A message bubble on the right, for messages sent by the person using the screen.
 *
 * @param message the message to show.
 * @param sender optional small label above the bubble, e.g. "Jeel (Owner)"; none if null.
 */
@Composable
fun yourMessage(
    message: Message,
    sender: String? = null
){

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End
    ){
        if (sender != null) Text(sender, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp))
        Box(
            modifier = Modifier
                .padding(5.dp)
                .wrapContentSize()
                .widthIn(5.dp, 300.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Forest30)
        ){
            Text(message.text, color = Color.White, modifier = Modifier.padding(10.dp))
        }
    }

}

/**
 * A message bubble on the left, for messages from the other person in the chat.
 *
 * @param message the message to show.
 * @param sender optional small label above the bubble, e.g. "Alex (Entrant)"; none if null.
 */
@Composable
fun otherMessage(
    message: Message,
    sender: String? = null
){
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start
    ){
        if (sender != null) Text(sender, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp))
        Box(
            modifier = Modifier
                .padding(10.dp)
                .wrapContentSize()
                .widthIn(5.dp, 300.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Gray200)
        ){
            Text(message.text, color = Color.Black, modifier = Modifier.padding(10.dp))
        }
    }
}