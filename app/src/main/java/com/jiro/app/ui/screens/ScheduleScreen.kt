package com.jiro.app.ui.screens
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class FocusPlan(val name:String,val date:String,val from:String,val until:String)
@Composable fun ScheduleScreen() {
 var dialog by remember { mutableStateOf(false) }
 var name by remember { mutableStateOf("") };var date by remember { mutableStateOf("") }
 var from by remember { mutableStateOf("") };var until by remember { mutableStateOf("") }
 val plans=remember { mutableStateListOf<FocusPlan>() }
 if(dialog) AlertDialog(onDismissRequest={dialog=false},containerColor=Color(0xFF1B2B43),title={Text("New focus schedule",color=Color.White)},
  text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
   PlanField(name,{name=it},"Session name");PlanField(date,{date=it},"Date · YYYY-MM-DD");PlanField(from,{from=it},"Start · 15:00");PlanField(until,{until=it},"End · 16:00")
  }},
  confirmButton={TextButton(onClick={if(name.isNotBlank()&&date.isNotBlank()&&from.isNotBlank()&&until.isNotBlank()){plans.add(FocusPlan(name.trim(),date.trim(),from.trim(),until.trim()));name="";date="";from="";until="";dialog=false}}){Text("Save",color=Color(0xFFD5DCE5))}},
  dismissButton={TextButton(onClick={dialog=false}){Text("Cancel",color=Color(0xFF9AAABD))}})
 Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF243A55),Color(0xFF101A2D)))).padding(horizontal=22.dp)) {
  Spacer(Modifier.height(26.dp));Text("PLANNER",color=Color(0xFF9AAABD),fontSize=10.sp,letterSpacing=2.sp)
  Spacer(Modifier.height(7.dp));Text("Protect your time.",color=Color.White,fontSize=25.sp,fontWeight=FontWeight.SemiBold)
  Text("Set it once. Plan your focus ahead.",color=Color(0xFF9AAABD),fontSize=13.sp)
  Spacer(Modifier.height(23.dp))
  Surface(color=Color(0x332D4058),shape=RoundedCornerShape(20.dp),modifier=Modifier.fillMaxWidth().border(1.dp,Color(0x33FFFFFF),RoundedCornerShape(20.dp))) {
   Column(Modifier.padding(17.dp)){Text("AUTOMATED FOCUS",color=Color(0xFF9AAABD),fontSize=10.sp,letterSpacing=1.5.sp);Spacer(Modifier.height(8.dp));Text("Scheduled sessions are designed to activate focus mode automatically.",color=Color.White,fontSize=14.sp,lineHeight=21.sp);Spacer(Modifier.height(7.dp));Text("Automatic blocking and saved schedules will be connected to Android permissions and database in the next implementation step.",color=Color(0xFF9AAABD),fontSize=11.sp,lineHeight=17.sp)}
  }
  Spacer(Modifier.height(24.dp));Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Text("Upcoming sessions",color=Color.White,fontSize=16.sp,fontWeight=FontWeight.SemiBold);Text("${plans.size} PLANNED",color=Color(0xFF9AAABD),fontSize=9.sp,letterSpacing=1.sp)}
  Spacer(Modifier.height(12.dp))
  if(plans.isEmpty()) Box(Modifier.fillMaxWidth().background(Color(0x222FFFFFFF),RoundedCornerShape(18.dp)).padding(24.dp),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Text("◷",color=Color(0xFFD5DCE5),fontSize=28.sp);Spacer(Modifier.height(8.dp));Text("No sessions planned",color=Color.White,fontSize=14.sp);Text("Add a class or study session.",color=Color(0xFF9AAABD),fontSize=11.sp)}}
  else plans.forEach { p -> Surface(color=Color(0x332D4058),shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth().padding(vertical=5.dp)){Row(Modifier.padding(15.dp),verticalAlignment=Alignment.CenterVertically){Box(Modifier.size(9.dp).background(Color(0xFFD5DCE5),CircleShape));Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f)){Text(p.name,color=Color.White,fontSize=14.sp,fontWeight=FontWeight.Medium);Text(p.date,color=Color(0xFF9AAABD),fontSize=11.sp)};Text("${p.from} – ${p.until}",color=Color(0xFFD5DCE5),fontSize=11.sp)}}}
  Spacer(Modifier.weight(1f))
  Button(onClick={dialog=true},modifier=Modifier.fillMaxWidth().height(54.dp),shape=RoundedCornerShape(17.dp),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFFD5DCE5),contentColor=Color(0xFF101A2D))){Text("+   Add focus schedule",fontWeight=FontWeight.SemiBold)}
  Spacer(Modifier.height(20.dp))
 }
}
@Composable private fun PlanField(value:String,onChange:(String)->Unit,label:String) {
 OutlinedTextField(value=value,onValueChange=onChange,label={Text(label)},singleLine=true,modifier=Modifier.fillMaxWidth(),
  colors=OutlinedTextFieldDefaults.colors(focusedTextColor=Color.White,unfocusedTextColor=Color.White,focusedBorderColor=Color(0xFFD5DCE5),unfocusedBorderColor=Color(0xFF68788D),focusedLabelColor=Color(0xFFD5DCE5),unfocusedLabelColor=Color(0xFF9AAABD)))
}
