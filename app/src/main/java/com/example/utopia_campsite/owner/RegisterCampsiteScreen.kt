package com.example.utopia_campsite.owner
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable

import com.example.utopia_campsite.ui.components.BlackButton
import com.example.utopia_campsite.ui.components.InputField

import com.example.utopia_campsite.owner.buildCampsite

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import android.location.Geocoder
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

//top level macro for checking if date formats are correct.
private val DATE_FORMAT = Regex("""\d{2}/\d{2}/\d{4}""")
private fun isValidDate(text: String): Boolean = DATE_FORMAT.matches(text)

/**
*Utopia 2.01.02, 2.01.01
*Lets a campsite owner fill out a form with details so that they can register a campsite and start creating lotteries for it.
*information that can be added: Name, photoUrl, address, a list of tags, # of lottery winners, lottery waitlist, description, max occupants, start and end registration dates, and start and end booking dates.
*
*Outstanding issues: Not reachable from NapApp, doesn't compile it's information to submit to CampsiteRepository. waiting for a decision to be made on whether we will use Aidan's screen or my screen.
*No owner ID.
*
 */

@Preview
@Composable


/**
*displays the form that a campsite owner uses to submit their campsite.
*
* @param repo: the campsite repository that the screen will use to submit its data.
 * @param onRegistered: called with the new campsite after submitting.
 */
fun RegisterCampsiteScreen(
    repo: CampsiteRepository = remember { CampsiteRepository() },
    onRegistered: () -> Unit = {}
){
    var name by remember { mutableStateOf("") }
    var photoUrl by remember {mutableStateOf("")}
    var address by remember { mutableStateOf("") }
    val tags = remember { mutableStateListOf<String>() }
    var showTags by remember { mutableStateOf(false) }
    var lotteryWinners by remember { mutableStateOf("") }
    var waitlistCapacity by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var maxOccupants by remember { mutableStateOf("") }
    var regStart by remember { mutableStateOf("") }
    var regEnd by remember { mutableStateOf("") }
    var bookStart by remember { mutableStateOf("") }
    var bookEnd by remember { mutableStateOf("") }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var submitting by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    /**
     *starts a coroutine that checks if the address can be converted into a valid pair of long and lat coords using the android geocoder
     *
     * @param submitting: boolean. disables the submit button while true to prevent multiple submissions.
     * @param statusMessage: string. contains error message if there is one, else null.
     */

    fun submit() {
        submitting = true
        statusMessage = null
        val capacity = waitlistCapacity.toIntOrNull()
        val winners = lotteryWinners.toIntOrNull()

        if (waitlistCapacity.isNotBlank() &&
            (capacity == null || capacity <= 0)
        ) {
            submitting = false
            statusMessage = "Waitlist capacity must be a positive number."
            return
        }
        if (capacity != null && winners != null && capacity < winners) {
            submitting = false
            statusMessage = "Waitlist capacity cannot be less than the number of winners."
            return
        }

        scope.launch {
            // buildCampsite needs latitude/longitude,
            val coords = if (address.isBlank()) null else withContext(Dispatchers.IO) {
                try {
                    @Suppress("DEPRECATION")
                    Geocoder(context, Locale.getDefault())
                        .getFromLocationName(address.trim(), 1)
                        ?.firstOrNull()
                } catch (e: Exception) {
                    null
                }
            }
            if (address.isNotBlank() && coords == null) {
                submitting = false
                statusMessage = "Couldn't find that address. Check it and try again."
                return@launch
            }
            val campsite = buildCampsite(
                name = name,
                address = address,
                description = description,
                maxOccupancy = maxOccupants,
                latitude = coords?.latitude?.toString() ?: "",
                longitude = coords?.longitude?.toString() ?: "",
                photoUrl = photoUrl,
                tags = tags.joinToString(","),   // the screen keeps a list, buildCampsite wants a comma string
                lotteryWinners = lotteryWinners,
                registrationStart = regStart,
                registrationEnd = regEnd,
                bookingStart = bookStart,
                bookingEnd = bookEnd,
                waitlistCapacity = capacity
            )
            if (campsite == null) {
                submitting = false
                statusMessage = "Please fill in every required field and check your dates."
                return@launch
            }
            repo.addCampsite(
                campsite,
                onSuccess = { submitting = false; onRegistered() },
                onFailure = { submitting = false; statusMessage = "Registration failed: ${it.message}" }

            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        //Title text, bolded
        Text(
            "Register Campsite Listing",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        //name input field
        Label("Campsite Name")
        InputField(name, {name=it})
        Row(horizontalArrangement=Arrangement.spacedBy(16.dp)){
            Column(
                modifier=Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                //image PLACEHOLDER BOX. because we are storing imageURL as a string right now instead of an actual URI, im keeping this as a placeholder until I get time to fix it in sprint 2.
                Box(
                    modifier =Modifier
                        .size(120.dp)
                        .border(3.dp,Color.Black, RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center

                ){
                    Text("+", fontSize = 40.sp)
                }
                InputField(
                    value = photoUrl,
                    onChange = {photoUrl = it},
                    placeholder = "Image URL"


                )
            }
            Column(
                modifier=Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy((8.dp))
            ){
                //Location input field.
                Label("Location")
                InputField(
                    value = address,
                    onChange = {address=it},
                    placeholder = "e.g. 116 St & 85 Ave, Edmonton, AB"
                )
                //Tags button.
                BlackButton(
                    text =  "Tag(s)",
                    onClick = {showTags=true}
                )
            }


            if(showTags){
                //add tags to the list of tags, one at a time.
                // creates a working copy of tags to edit ("draftTags") and opens a dialog box to add tags.
                var draftTags = remember {tags.toMutableStateList()}
                var newTag by remember {mutableStateOf("")}

                fun addTag(){
                    val t = newTag.trim()
                    if(t.isNotEmpty() && t !in draftTags) draftTags.add(t)
                    newTag = ""
                }
                Dialog(onDismissRequest = {showTags = false}){
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        tonalElevation = 6.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text("Tags (One required)", style = MaterialTheme.typography.titleLarge)

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                InputField(
                                    value = newTag,
                                    onChange = { newTag = it },
                                    placeholder = "e.g lakeside",
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { addTag() }, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)) { Text("Add") }
                            }

                        //flowrow and input chip create that "pill box" list of tags. flowrow ensures that all tags are displayed.
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            draftTags.forEach { tag ->
                                InputChip(
                                    selected = false,
                                    onClick = { draftTags.remove(tag) },
                                    label = { Text(tag) },
                                    trailingIcon = { Text("✕") }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = {
                                tags.clear()
                                tags.addAll(draftTags)
                                showTags = false
                            }, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                            ) { Text("Done") }
                        }
                    }
                    }
                }
            }
        }
        //END PHOTO, LOCATION, AND TAGS ROW.

        //other fields. way easier to implement.
        Label("Number of Winners")
        InputField(
            value = lotteryWinners,
            onChange = {lotteryWinners=it},
            placeholder="e.g 10",
            keyboard = KeyboardType.Number
            )

        Label("Waitlist Capacity (Optional)")
        InputField(
            value = waitlistCapacity,
            onChange = { waitlistCapacity = it },
            placeholder = "Leave empty for unlimited",
            keyboard = KeyboardType.Number
        )

        Label("Description")
        InputField(
            value = description,
            onChange = { description = it },
            placeholder = "Description...",
            singleLine = false,
            modifier = Modifier.heightIn(min = 80.dp)
        )

        Label("Registration Period")
        DateRow(
            start = regStart, end = regEnd,
            onStart = { regStart = it }, onEnd = { regEnd = it }
        )

        Label("Booking Period")
        DateRow(
            start = bookStart, end = bookEnd,
            onStart = { bookStart = it }, onEnd = { bookEnd = it }
        )

        Label("Maximum Occupants")
        InputField(
            value = maxOccupants,
            onChange = { maxOccupants = it},
            placeholder = "Capacity...",
            keyboard = KeyboardType.Number
        )

        statusMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
        }
        Button(
                onClick = { submit() },
        enabled = !submitting,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        shape = RoundedCornerShape(50),
        modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
        Text(if (submitting) "Saving..." else "Create Campsite Listing")
    }

    }
}

@Composable
private fun Label(text:String){
    Text(text, fontSize = 14.sp)
}

/**
 * composable reusable function that creates 2 input fields for start and end dates.
 * uses the regex declared at the top of this function to ensure that dates are submitted in the correct format.
 *
 * @param start: first date.
 * @param end: second date.
 *
 */
@Composable
private fun DateRow(
    start: String,
    end: String,
    onStart: (String) -> Unit,
    onEnd: (String) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Label("Start Date")
            InputField(
                value = start,
                onChange = onStart,
                placeholder = "DD/MM/YYYY",
                isError = start.isNotEmpty() && !isValidDate(start)
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Label("End Date")
            InputField(
                value = end,
                onChange = onEnd,
                placeholder = "DD/MM/YYYY",
                isError = end.isNotEmpty() && !isValidDate(end)
            )
        }
    }
}