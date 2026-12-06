package com.jiro.app.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jiro.app.R
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale

private val SBg = Color(0xFF020817)
private val SText = Color(0xFFF1F5FF)
private val SMuted = Color(0xFF8FA4CC)
private val SBright = Color(0xFF75A7FF)
private val SPixel = FontFamily(Font(R.font.silkscreen_regular))
private data class FocusPlan(val id: Long, val title: String, val date: String, val start: String, val end: String, val enabled: Boolean)

@Composable
fun ScheduleScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("jiro_schedules", Context.MODE_PRIVATE) }
    val plans = remember { mutableStateListOf<FocusPlan>() }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var showCreate by remember { mutableStateOf(false) }
    var calendarMode by remember { mutableStateOf("WEEKLY") }
    var title by remember { mutableStateOf("") }
    var start by remember { mutableStateOf("09:00") }
    var end by remember { mutableStateOf("10:00") }
    var error by remember { mutableStateOf("") }

    fun savePlans() {
        val data = JSONArray()
        plans.forEach { p -> data.put(JSONObject().put("id", p.id).put("title", p.title).put("date", p.date).put("start", p.start).put("end", p.end).put("enabled", p.enabled)) }
        prefs.edit().putString("plans", data.toString()).apply()
    }
    LaunchedEffect(Unit) {
        runCatching {
            val data = JSONArray(prefs.getString("plans", "[]") ?: "[]")
            for (i in 0 until data.length()) {
                val o = data.getJSONObject(i)
                plans.add(FocusPlan(o.optLong("id"), o.optString("title"), o.optString("date"), o.optString("start"), o.optString("end"), o.optBoolean("enabled", true)))
            }
        }
    }
    val activeCount = plans.count { it.enabled }
    val monthPlans = plans.filter { runCatching { YearMonth.from(LocalDate.parse(it.date)) == month }.getOrDefault(false) }
    val dayPlans = plans.filter { it.date == selectedDate.toString() }.sortedBy { it.start }
    val activePlans = plans.filter { it.enabled }.sortedWith(compareBy<FocusPlan> { it.date }.thenBy { it.start })
    val motion = rememberInfiniteTransition(label = "scheduleAmbient")
    val drift by motion.animateFloat(0f, 1f, infiniteRepeatable(tween(6500, easing = LinearEasing), RepeatMode.Reverse), label = "drift")

    Box(Modifier.fillMaxSize().background(SBg)) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF071733), SBg, Color(0xFF030B1D)))))
        Canvas(Modifier.fillMaxSize()) {
            val pts = listOf(Offset(size.width*.12f,size.height*(.18f+drift*.025f)),Offset(size.width*.84f,size.height*(.24f-drift*.03f)),Offset(size.width*.24f,size.height*(.68f+drift*.02f)),Offset(size.width*.9f,size.height*(.82f-drift*.02f)))
            pts.forEachIndexed { i,p -> drawCircle(Color(0xFF3287FF).copy(alpha=.48f),if(i==1) 2.2.dp.toPx() else 1.4.dp.toPx(),p); drawCircle(Color(0xFF2865FF).copy(alpha=.09f),14.dp.toPx(),p) }
            drawCircle(Color(0xFF1459D9).copy(alpha=.09f),size.width*.36f,Offset(size.width*1.04f,size.height*.18f))
            drawCircle(Color(0xFF1459D9).copy(alpha=.07f),size.width*.3f,Offset(size.width*-.08f,size.height*.8f))
        }
        Column(Modifier.fillMaxSize().padding(horizontal=19.dp).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                Text("JIRO",fontFamily=SPixel,color=SText,fontSize=17.sp,letterSpacing=2.sp)
                Box(Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF0A1732)).border(1.dp,Color(0xFF2865FF).copy(alpha=.8f),CircleShape),contentAlignment=Alignment.Center) { Icon(Icons.Rounded.CalendarMonth,null,tint=SBright,modifier=Modifier.size(20.dp)) }
            }
            Spacer(Modifier.height(27.dp))
            Text("Scheduling",color=SText,fontFamily=FontFamily.SansSerif,fontSize=29.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=(-1.1).sp)
            Text("Plan your focus time.",color=Color(0xFF8499CE),fontSize=14.sp)
            Spacer(Modifier.height(22.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
                Text("ACTIVE SCHEDULES", fontFamily=SPixel, color=SText, fontSize=10.sp)
                Spacer(Modifier.width(10.dp))
                Box(Modifier.clip(CircleShape).background(Color(0xFF123B35)).padding(horizontal=10.dp, vertical=5.dp)) {
                    Text("$activeCount ACTIVE", color=Color(0xFF35D99A), fontSize=9.sp, fontWeight=FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(12.dp))
            Column(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xE610203F), Color(0xD908142B))))
                    .border(1.dp, Color(0xFF28477D).copy(alpha=.72f), RoundedCornerShape(24.dp))
                    .pointerInput(calendarMode, selectedDate) {
                        var drag = 0f
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { _, amount -> drag += amount },
                            onDragEnd = {
                                if (kotlin.math.abs(drag) > 55f) {
                                    val step = if (drag < 0) 1L else -1L
                                    if (calendarMode == "WEEKLY") {
                                        selectedDate = selectedDate.plusWeeks(step)
                                        month = YearMonth.from(selectedDate)
                                    } else {
                                        month = month.plusMonths(step)
                                        selectedDate = month.atDay(selectedDate.dayOfMonth.coerceAtMost(month.lengthOfMonth()))
                                    }
                                }
                                drag = 0f
                            }
                        )
                    }
                    .padding(15.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color(0xFF172746)).padding(4.dp)) {
                        listOf("WEEKLY", "MONTHLY").forEach { mode ->
                            val selected = calendarMode == mode
                            Box(Modifier.weight(1f).clip(RoundedCornerShape(11.dp))
                                .background(if (selected) Color(0xFFF1F5FF) else Color.Transparent)
                                .clickable { calendarMode = mode }
                                .padding(vertical=11.dp), contentAlignment=Alignment.Center) {
                                Text(mode.lowercase().replaceFirstChar { it.uppercase() }, color=if(selected) Color(0xFF071326) else SMuted, fontSize=12.sp, fontWeight=if(selected) FontWeight.SemiBold else FontWeight.Normal)
                            }
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(Modifier.size(44.dp).clip(CircleShape).background(Color(0xFF142542)).border(1.dp,Color(0xFF355786),CircleShape),contentAlignment=Alignment.Center) {
                        Icon(Icons.Rounded.CalendarMonth,null,tint=SText,modifier=Modifier.size(21.dp))
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
                    Text(if(calendarMode=="WEEKLY") selectedDate.format(DateTimeFormatter.ofPattern("MMMM",Locale.ENGLISH)) else month.format(DateTimeFormatter.ofPattern("MMMM",Locale.ENGLISH)),
                        color=SText,fontSize=34.sp,fontWeight=FontWeight.Light,modifier=Modifier.weight(1f),maxLines=1,overflow=TextOverflow.Ellipsis)
                    Text(if(calendarMode=="WEEKLY") selectedDate.dayOfMonth.toString() else month.year.toString(),color=SText,fontSize=48.sp,fontWeight=FontWeight.Light)
                }
                Spacer(Modifier.height(16.dp))
                if (calendarMode == "WEEKLY") {
                    val monday = selectedDate.minusDays((selectedDate.dayOfWeek.value-1).toLong())
                    val weekDates = (0..6).map { monday.plusDays(it.toLong()) }
                    Row(Modifier.fillMaxWidth()) {
                        weekDates.forEach { day ->
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                                .clickable { selectedDate=day; month=YearMonth.from(day) }
                                .padding(vertical=5.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                                Text(day.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT,Locale.ENGLISH).take(3),color=SMuted,fontSize=9.sp)
                                Spacer(Modifier.height(5.dp))
                                Box(Modifier.size(34.dp).clip(CircleShape)
                                    .background(if(day==selectedDate) Brush.linearGradient(listOf(Color(0xFF287CFF),Color(0xFF1B4CC8))) else Brush.linearGradient(listOf(Color.Transparent,Color.Transparent))),
                                    contentAlignment=Alignment.Center) {
                                    Text(day.dayOfMonth.toString(),color=SText,fontSize=13.sp,fontWeight=if(day==selectedDate) FontWeight.Bold else FontWeight.Normal)
                                }
                                Spacer(Modifier.height(3.dp))
                                Box(Modifier.size(3.dp).background(if(plans.any{it.enabled && it.date==day.toString()}) SBright else Color.Transparent,CircleShape))
                            }
                        }
                    }
                } else {
                    val offset=month.atDay(1).dayOfWeek.value-1
                    val count=((offset+month.lengthOfMonth()+6)/7)*7
                    Row(Modifier.fillMaxWidth()) {
                        listOf("M","T","W","T","F","S","S").forEach { Box(Modifier.weight(1f),contentAlignment=Alignment.Center){Text(it,color=SMuted,fontSize=10.sp)} }
                    }
                    Spacer(Modifier.height(8.dp))
                    for(week in 0 until count/7) Row(Modifier.fillMaxWidth()) {
                        for(col in 0..6) {
                            val number=week*7+col-offset+1
                            val valid=number in 1..month.lengthOfMonth()
                            val day=if(valid) month.atDay(number) else null
                            val marked=day!=null && plans.any{it.enabled && it.date==day.toString()}
                            val chosen=day==selectedDate
                            Box(Modifier.weight(1f).height(42.dp).padding(2.dp).clip(RoundedCornerShape(11.dp))
                                .background(if(chosen) Brush.verticalGradient(listOf(Color(0xFF347EFF),Color(0xFF1746B5))) else Brush.verticalGradient(listOf(Color.Transparent,Color.Transparent)))
                                .clickable(enabled=valid){selectedDate=day!!},contentAlignment=Alignment.Center) {
                                if(valid) Column(horizontalAlignment=Alignment.CenterHorizontally) {
                                    Text(number.toString(),color=SText,fontSize=12.sp,fontWeight=if(chosen) FontWeight.Bold else FontWeight.Normal)
                                    Spacer(Modifier.height(2.dp))
                                    Box(Modifier.size(4.dp).background(if(marked) SBright else Color.Transparent,CircleShape))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF52709D).copy(alpha=.28f)))
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.End) {
                    Row(Modifier.clip(CircleShape).background(Brush.horizontalGradient(listOf(Color(0xFF347EFF),Color(0xFF1B4CC8))))
                        .clickable { title="";error="";start="09:00";end="10:00";showCreate=true }
                        .padding(horizontal=18.dp,vertical=11.dp),verticalAlignment=Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Add,null,tint=Color.White,modifier=Modifier.size(19.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Create Schedule",color=Color.White,fontSize=12.sp,fontWeight=FontWeight.SemiBold)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                Column { Text(selectedDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM",Locale.ENGLISH)),color=SText,fontSize=14.sp,fontWeight=FontWeight.SemiBold); Text("Scheduled sessions",color=SMuted,fontSize=10.sp) }
                Text(dayPlans.size.toString()+" SESSIONS",color=SBright,fontFamily=SPixel,fontSize=8.sp)
            }
            Spacer(Modifier.height(8.dp))
            if(dayPlans.isEmpty()) {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(Color(0x66101F3B)).border(1.dp,Color(0xFF29436E).copy(alpha=.55f),RoundedCornerShape(17.dp)).padding(vertical=18.dp),contentAlignment=Alignment.Center) {
                    Column(horizontalAlignment=Alignment.CenterHorizontally) { Icon(Icons.Rounded.Schedule,null,tint=SBright,modifier=Modifier.size(24.dp)); Spacer(Modifier.height(6.dp)); Text("No schedules for this date",color=SText,fontSize=12.sp); Text("Create a schedule to reserve this time",color=SMuted,fontSize=10.sp) }
                }
            } else Column(verticalArrangement=Arrangement.spacedBy(7.dp)) {
                dayPlans.forEach { plan ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Color(0xCC0D1C37)).border(1.dp,Color(0xFF2C4D83).copy(alpha=.58f),RoundedCornerShape(15.dp)).padding(horizontal=11.dp,vertical=9.dp),verticalAlignment=Alignment.CenterVertically) {
                        Box(Modifier.width(3.dp).height(40.dp).clip(CircleShape).background(if(plan.enabled) Color(0xFF2865FF) else SMuted.copy(alpha=.4f)))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) { Text(plan.title,color=SText,fontSize=12.sp,fontWeight=FontWeight.SemiBold); Text(plan.start+" — "+plan.end,color=SBright,fontSize=11.sp) }
                        Switch(checked=plan.enabled,onCheckedChange={v->val i=plans.indexOfFirst{it.id==plan.id};if(i>=0){plans[i]=plans[i].copy(enabled=v);savePlans()}},modifier=Modifier.height(28.dp),colors=SwitchDefaults.colors(checkedThumbColor=Color.White,checkedTrackColor=Color(0xFF2865FF),uncheckedThumbColor=SMuted,uncheckedTrackColor=Color(0xFF26364F)))
                        IconButton(onClick={plans.removeAll{it.id==plan.id};savePlans()}) { Icon(Icons.Rounded.DeleteOutline,null,tint=SMuted,modifier=Modifier.size(19.dp)) }
                    }
                }
            }
            Spacer(Modifier.height(9.dp))
        }
    }

    if(showCreate) AlertDialog(onDismissRequest={showCreate=false},containerColor=Color(0xFF0D1A32),title={Text("Create Schedule",color=SText,fontFamily=SPixel,fontSize=12.sp)},text={
        Column(verticalArrangement=Arrangement.spacedBy(11.dp)) {
            OutlinedTextField(value=title,onValueChange={title=it},label={Text("Schedule name")},singleLine=true,colors=OutlinedTextFieldDefaults.colors(focusedTextColor=SText,unfocusedTextColor=SText,focusedBorderColor=SBright,unfocusedBorderColor=SMuted,focusedLabelColor=SBright,unfocusedLabelColor=SMuted))
            PickerRow("DATE",selectedDate.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy")),Icons.Rounded.CalendarMonth) {
                val c=Calendar.getInstance().apply{set(selectedDate.year,selectedDate.monthValue-1,selectedDate.dayOfMonth)}
                DatePickerDialog(context,{_,y,m,d->selectedDate=LocalDate.of(y,m+1,d);month=YearMonth.from(selectedDate)},c.get(Calendar.YEAR),c.get(Calendar.MONTH),c.get(Calendar.DAY_OF_MONTH)).show()
            }
            PickerRow("START TIME",start,Icons.Rounded.Schedule) { val p=start.split(":");TimePickerDialog(context,{_,h,m->start="%02d:%02d".format(h,m)},p[0].toInt(),p[1].toInt(),true).show() }
            PickerRow("END TIME",end,Icons.Rounded.Schedule) { val p=end.split(":");TimePickerDialog(context,{_,h,m->end="%02d:%02d".format(h,m)},p[0].toInt(),p[1].toInt(),true).show() }
            if(error.isNotBlank()) Text(error,color=Color(0xFFFF8D8D),fontSize=11.sp)
        }
    },confirmButton={TextButton(onClick={
        val s=start.split(":").let{it[0].toInt()*60+it[1].toInt()}
        val e=end.split(":").let{it[0].toInt()*60+it[1].toInt()}
        when { title.isBlank()->error="Enter a schedule name."; e<=s->error="End time must be later than start time."; selectedDate.isBefore(LocalDate.now())->error="Choose today or a future date."; else->{plans.add(FocusPlan(System.currentTimeMillis(),title.trim(),selectedDate.toString(),start,end,true));savePlans();showCreate=false;title="";error=""} }
    }){Text("SAVE SCHEDULE",color=SBright,fontWeight=FontWeight.Bold)}},dismissButton={TextButton(onClick={showCreate=false}){Text("CANCEL",color=SMuted)}})
}

@Composable
private fun PickerRow(label:String,value:String,icon:androidx.compose.ui.graphics.vector.ImageVector,onClick:()->Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(Color(0xFF142542)).border(1.dp,Color(0xFF355786).copy(alpha=.7f),RoundedCornerShape(13.dp)).clickable(onClick=onClick).padding(horizontal=12.dp,vertical=11.dp),verticalAlignment=Alignment.CenterVertically) {
        Icon(icon,null,tint=SBright,modifier=Modifier.size(19.dp)); Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)){Text(label,color=SMuted,fontSize=8.sp,letterSpacing=1.sp);Spacer(Modifier.height(3.dp));Text(value,color=SText,fontSize=12.sp)}
        Icon(Icons.Rounded.ChevronRight,null,tint=SMuted,modifier=Modifier.size(18.dp))
    }
}
