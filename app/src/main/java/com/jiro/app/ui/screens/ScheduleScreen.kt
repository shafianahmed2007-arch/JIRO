package com.jiro.app.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.*
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.LocalTextStyle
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
private val ScheduleFont = FontFamily(Font(R.font.space_grotesk))
private data class FocusPlan(val id: Long, val title: String, val date: String, val start: String, val end: String, val enabled: Boolean)

@Composable
fun ScheduleScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("jiro_schedules", Context.MODE_PRIVATE) }
    val plans = remember { mutableStateListOf<FocusPlan>() }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var mode by remember { mutableStateOf("WEEKLY") }
    var editor by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<Long?>(null) }
    var title by remember { mutableStateOf("") }
    var start by remember { mutableStateOf("09:00") }
    var end by remember { mutableStateOf("10:00") }
    var error by remember { mutableStateOf("") }

    fun persist() {
        val json = JSONArray()
        plans.forEach { p -> json.put(JSONObject().put("id",p.id).put("title",p.title).put("date",p.date).put("start",p.start).put("end",p.end).put("enabled",p.enabled)) }
        prefs.edit().putString("plans",json.toString()).apply()
    }
    LaunchedEffect(Unit) {
        runCatching {
            val json = JSONArray(prefs.getString("plans","[]") ?: "[]")
            for (i in 0 until json.length()) {
                val o = json.getJSONObject(i)
                plans.add(FocusPlan(o.optLong("id"),o.optString("title"),o.optString("date"),o.optString("start"),o.optString("end"),o.optBoolean("enabled",true)))
            }
        }
    }
    fun create() { editingId=null; title=""; start="09:00"; end="10:00"; error=""; editor=true }
    fun edit(p: FocusPlan) { editingId=p.id; title=p.title; selectedDate=LocalDate.parse(p.date); month=YearMonth.from(selectedDate); start=p.start; end=p.end; error=""; editor=true }

    val activeCount = plans.count { it.enabled }
    val dayPlans = plans.filter { it.date == selectedDate.toString() }.sortedBy { it.start }
    val ambient = rememberInfiniteTransition(label="scheduleAmbient")
    val headerGlow by ambient.animateFloat(.10f,.24f,infiniteRepeatable(tween(4200,easing=FastOutSlowInEasing),RepeatMode.Reverse),label="headerGlow")
    val shapePhase by ambient.animateFloat(0f,1f,infiniteRepeatable(tween(18000,easing=LinearEasing),RepeatMode.Reverse),label="shapePhase")
    val wavePhase by ambient.animateFloat(0f,1f,infiniteRepeatable(tween(2600,easing=LinearEasing),RepeatMode.Restart),label="wavePhase")

    Box(Modifier.fillMaxSize().background(SBg)) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF071733),SBg,Color(0xFF030B1D)))))
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(Brush.radialGradient(listOf(Color(0xFF102F91).copy(.35f), Color.Transparent), Offset(w * .5f, h * .28f), w * .78f), w * .78f, Offset(w * .5f, h * .28f))
            drawCircle(Brush.radialGradient(listOf(Color(0xFF09245F).copy(.26f), Color.Transparent), Offset(w, h), w * .72f), w * .72f, Offset(w, h))

            // Very subtle geometric accents, matching the Welcome / Get Started atmosphere.
            drawCircle(Color(0xFF568BFF).copy(alpha = .045f), radius = w * .24f, center = Offset(w * (.94f - .075f * shapePhase), h * (.20f + .055f * shapePhase)), style = Stroke(width = 1.2.dp.toPx()))
            drawCircle(Color(0xFF568BFF).copy(alpha = .035f), radius = w * .34f, center = Offset(w * (.96f - .035f * shapePhase), h * (.18f + .025f * shapePhase)), style = Stroke(width = 1.dp.toPx()))
            rotate(degrees = shapePhase * 42f, pivot = Offset(w * .16f, h * .58f)) {
                drawRoundRect(Color(0xFF6C9DFF).copy(alpha = .035f), topLeft = Offset(w * .05f, h * .48f), size = androidx.compose.ui.geometry.Size(w * .22f, w * .22f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx()), style = Stroke(width = 1.dp.toPx()))
            }
            drawRoundRect(Color(0xFF6C9DFF).copy(alpha = .03f), topLeft = Offset(w * (.76f + .065f * shapePhase), h * (.66f - .055f * shapePhase)), size = androidx.compose.ui.geometry.Size(w * .15f, w * .15f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx()), style = Stroke(width = 1.dp.toPx()))
            drawCircle(Color(0xFF8CB8FF).copy(alpha = .07f), radius = 2.dp.toPx(), center = Offset(w * .13f, h * (.34f + .055f * shapePhase)))
            drawCircle(Color(0xFF8CB8FF).copy(alpha = .06f), radius = 2.dp.toPx(), center = Offset(w * .86f, h * (.52f - .05f * shapePhase)))
            // Floating dust motes: each particle drifts on its own slow path and softly pulses.
            repeat(14) { i ->
                val seed = i.toFloat()
                val baseX = ((i * 73 + 31) % 997) / 997f * w
                val baseY = ((i * 137 + 83) % 991) / 991f * h
                val phase = shapePhase * 6.283f + seed * 1.71f
                val x = baseX + kotlin.math.sin(phase * .72f) * (8.dp.toPx() + (i % 4) * 2.dp.toPx())
                val y = baseY + kotlin.math.cos(phase) * (19.dp.toPx() + (i % 5) * 3.dp.toPx())
                val pulse = .075f + ((kotlin.math.sin(phase * 1.35f) + 1f) * .045f)
                val radius = (1.2f + (i % 4) * .48f).dp.toPx()
                drawCircle(Color(0xFF9BC3FF).copy(alpha = pulse * .34f), radius = radius * 3.2f, center = Offset(x, y))
                drawCircle(Color(0xFFC5DDFF).copy(alpha = pulse), radius = radius, center = Offset(x, y))
                if (i % 5 == 0) {
                    val tail = 7.dp.toPx() + (i % 3) * 2.dp.toPx()
                    drawLine(
                        Color(0xFF8AB8FF).copy(alpha = pulse * .48f),
                        Offset(x - 1.dp.toPx(), y + tail),
                        Offset(x + 1.dp.toPx(), y - tail),
                        strokeWidth = .8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            // Slow, soft blue nebula glows that drift independently behind the timer.
            val glowShift = kotlin.math.sin(shapePhase * 6.283f) * 18.dp.toPx()
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFF2D69FF).copy(alpha = .11f), Color.Transparent), Offset(w * .16f, h * .62f + glowShift), w * .24f),
                radius = w * .24f,
                center = Offset(w * .16f, h * .62f + glowShift)
            )
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFF6CA2FF).copy(alpha = .085f), Color.Transparent), Offset(w * .88f, h * .34f - glowShift), w * .20f),
                radius = w * .20f,
                center = Offset(w * .88f, h * .34f - glowShift)
            )
        }
        CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.copy(fontFamily=ScheduleFont)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=20.dp)) {
            Spacer(Modifier.height(14.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Brush.radialGradient(listOf(Color(0xFF164A9A).copy(alpha=headerGlow),Color(0xFF071733),Color.Transparent))).padding(top=10.dp,bottom=15.dp)) {
                Text("JIRO",fontFamily=SPixel,color=SText,fontSize=17.sp,letterSpacing=2.sp)
                Spacer(Modifier.height(19.dp))
                Text("Scheduling",fontFamily=ScheduleFont,color=SText,fontSize=31.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=(-1.1).sp)
                Text("Plan your focus time.",color=Color(0xFF8499CE),fontSize=14.sp)
            }
            Spacer(Modifier.height(21.dp))
            Row(verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).background(Color(0xFF2585FF),CircleShape))
                Spacer(Modifier.width(9.dp))
                Text("Your Schedules",color=SText,fontSize=15.sp,fontWeight=FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Row(Modifier.clip(CircleShape).background(Color(0xFF102C3A)).border(1.dp,Color(0xFF1B796F).copy(alpha=.45f),CircleShape).padding(horizontal=12.dp,vertical=7.dp),verticalAlignment=Alignment.CenterVertically) {
                    Box(Modifier.size(7.dp).background(Color(0xFF10C9B8),CircleShape)); Spacer(Modifier.width(7.dp))
                    Text("$activeCount Active",color=Color(0xFFB9D9E9),fontSize=11.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(25.dp)).background(Brush.verticalGradient(listOf(Color(0xE610203F),Color(0xD908142B))))
                .border(1.dp,Color(0xFF28477D).copy(alpha=.72f),RoundedCornerShape(25.dp))
.animateContentSize(animationSpec=tween(430,easing=FastOutSlowInEasing))
.padding(16.dp)) {
                Row(Modifier.fillMaxWidth().clip(CircleShape).background(Color(0xFF09162E)).padding(4.dp)) {
                    listOf("WEEKLY","MONTHLY").forEach { m ->
                        val chosen=mode==m
                        Box(Modifier.weight(1f).clip(CircleShape).background(if(chosen) Brush.horizontalGradient(listOf(Color(0xFF287CFF),Color(0xFF1746B5))) else Brush.horizontalGradient(listOf(Color.Transparent,Color.Transparent))).clickable{mode=m}.padding(vertical=11.dp),contentAlignment=Alignment.Center) {
                            Text(m.lowercase().replaceFirstChar{it.uppercase()},color=if(chosen) Color.White else SMuted,fontSize=12.sp,fontWeight=if(chosen) FontWeight.SemiBold else FontWeight.Normal)
                        }
                    }
                }
                Spacer(Modifier.height(17.dp))
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Box(Modifier.size(38.dp).clip(CircleShape).background(Color(0xFF142542)).border(1.dp,Color(0xFF355786),CircleShape).clickable{
                        if(mode=="WEEKLY") selectedDate=selectedDate.minusWeeks(1) else { month=month.minusMonths(1); selectedDate=month.atDay(selectedDate.dayOfMonth.coerceAtMost(month.lengthOfMonth())) }; month=YearMonth.from(selectedDate)
                    },contentAlignment=Alignment.Center){Icon(Icons.Rounded.ChevronLeft,null,tint=SText)}
                    Column(Modifier.weight(1f).padding(horizontal=5.dp).clip(RoundedCornerShape(12.dp)).clickable{
                        val c=Calendar.getInstance().apply{set(selectedDate.year,selectedDate.monthValue-1,selectedDate.dayOfMonth)}
                        DatePickerDialog(context,{_,y,m,d->selectedDate=LocalDate.of(y,m+1,d);month=YearMonth.from(selectedDate)},c.get(Calendar.YEAR),c.get(Calendar.MONTH),c.get(Calendar.DAY_OF_MONTH)).show()
                    }.padding(horizontal=4.dp,vertical=3.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                        AnimatedContent(targetState=if(mode=="WEEKLY") selectedDate.format(DateTimeFormatter.ofPattern("MMMM yyyy",Locale.ENGLISH)) else month.format(DateTimeFormatter.ofPattern("MMMM yyyy",Locale.ENGLISH)),transitionSpec={ fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },label="monthTitle") { value ->
                            Text(value,color=SText,fontSize=16.sp,fontWeight=FontWeight.SemiBold,maxLines=1,softWrap=false,overflow=TextOverflow.Ellipsis)
                        }
                        Text("Tap to choose date",color=SMuted,fontSize=9.sp,maxLines=1)
                    }
                    Box(Modifier.size(38.dp).clip(CircleShape).background(Color(0xFF142542)).border(1.dp,Color(0xFF355786),CircleShape).clickable{
                        if(mode=="WEEKLY") selectedDate=selectedDate.plusWeeks(1) else { month=month.plusMonths(1); selectedDate=month.atDay(selectedDate.dayOfMonth.coerceAtMost(month.lengthOfMonth())) }; month=YearMonth.from(selectedDate)
                    },contentAlignment=Alignment.Center){Icon(Icons.Rounded.ChevronRight,null,tint=SText)}
                }
                Spacer(Modifier.height(17.dp))
                AnimatedContent(targetState=mode,transitionSpec={
                    (slideInHorizontally(animationSpec=tween(420,easing=FastOutSlowInEasing)){it/5}+fadeIn(tween(300))) togetherWith
                    (slideOutHorizontally(animationSpec=tween(300,easing=FastOutSlowInEasing)){-it/5}+fadeOut(tween(220)))
                },label="calendarModeTransition") { displayMode ->
                if(displayMode=="WEEKLY") {
                    val monday=selectedDate.minusDays((selectedDate.dayOfWeek.value-1).toLong())
                    Row(Modifier.fillMaxWidth()) {
                        (0..6).map{monday.plusDays(it.toLong())}.forEach{day->
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(13.dp)).clickable{selectedDate=day;month=YearMonth.from(day)}.padding(vertical=7.dp),horizontalAlignment=Alignment.CenterHorizontally){
                                Text(day.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT,Locale.ENGLISH).take(3),color=SMuted,fontSize=9.sp)
                                Spacer(Modifier.height(8.dp))
                                Box(Modifier.size(37.dp).clip(CircleShape).background(if(day==selectedDate) Brush.linearGradient(listOf(Color(0xFF287CFF),Color(0xFF1B4CC8))) else Brush.linearGradient(listOf(Color.Transparent,Color.Transparent))),contentAlignment=Alignment.Center){Text(day.dayOfMonth.toString(),color=SText,fontSize=13.sp,fontWeight=if(day==selectedDate) FontWeight.Bold else FontWeight.Normal)}
                                Spacer(Modifier.height(4.dp))
                                Box(Modifier.size(4.dp).background(if(plans.any{it.enabled&&it.date==day.toString()}) SBright else Color.Transparent,CircleShape))
                            }
                        }
                    }
                } else {
                    Row(Modifier.fillMaxWidth()){listOf("Mon","Tue","Wed","Thu","Fri","Sat","Sun").forEach{Box(Modifier.weight(1f),contentAlignment=Alignment.Center){Text(it,color=SMuted,fontSize=9.sp)}}}
                    Spacer(Modifier.height(9.dp))
                    val offset=month.atDay(1).dayOfWeek.value-1
                    val cells=((offset+month.lengthOfMonth()+6)/7)*7
                    for(w in 0 until cells/7) Row(Modifier.fillMaxWidth()){
                        for(col in 0..6){
                            val n=w*7+col-offset+1; val valid=n in 1..month.lengthOfMonth()
                            val date=if(valid) month.atDay(n) else null
                            val marked=date!=null&&plans.any{it.enabled&&it.date==date.toString()}
                            val selected=date==selectedDate
                            Box(Modifier.weight(1f).height(43.dp).padding(2.dp).clip(RoundedCornerShape(11.dp)).background(if(selected) Brush.verticalGradient(listOf(Color(0xFF347EFF),Color(0xFF1746B5))) else Brush.verticalGradient(listOf(Color.Transparent,Color.Transparent))).clickable(enabled=valid){selectedDate=date!!},contentAlignment=Alignment.Center){
                                if(valid) Column(horizontalAlignment=Alignment.CenterHorizontally){Text(n.toString(),color=SText,fontSize=12.sp,fontWeight=if(selected) FontWeight.Bold else FontWeight.Normal);Spacer(Modifier.height(3.dp));Box(Modifier.size(4.dp).background(if(marked) SBright else Color.Transparent,CircleShape))}
                            }
                        }
                    }
                }
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f)){Text(selectedDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM",Locale.ENGLISH)),color=SText,fontSize=14.sp,fontWeight=FontWeight.SemiBold);Text("Your planned sessions",color=SMuted,fontSize=10.sp)}
                Text("${dayPlans.size} SCHEDULES",color=SBright,fontFamily=SPixel,fontSize=8.sp)
            }
            Spacer(Modifier.height(10.dp))
            if(dayPlans.isEmpty()) Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0x66101F3B)).border(1.dp,Color(0xFF29436E).copy(alpha=.55f),RoundedCornerShape(18.dp)).padding(vertical=22.dp),contentAlignment=Alignment.Center){
                Column(horizontalAlignment=Alignment.CenterHorizontally){Icon(Icons.Rounded.CalendarMonth,null,tint=SBright,modifier=Modifier.size(25.dp));Spacer(Modifier.height(7.dp));Text("Nothing planned yet",color=SText,fontSize=12.sp);Text("Create a schedule for this day",color=SMuted,fontSize=10.sp)}
            } else Column(verticalArrangement=Arrangement.spacedBy(9.dp)){
                dayPlans.forEach{p->
                    val active=p.enabled
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp)).background(if(active) Brush.horizontalGradient(listOf(Color(0xE6193970),Color(0xD90D1D3A))) else Brush.horizontalGradient(listOf(Color(0xCC0D1C37),Color(0xCC0A152B))))
                        .border(1.dp,if(active) Color(0xFF347EFF).copy(alpha=.75f) else Color(0xFF2C4267).copy(alpha=.55f),RoundedCornerShape(19.dp)).clickable{edit(p)}.padding(horizontal=13.dp,vertical=13.dp),verticalAlignment=Alignment.CenterVertically){
                        Box(Modifier.size(48.dp).clip(RoundedCornerShape(15.dp)).background(if(active) Color(0xFF17458D) else Color(0xFF17243D)),contentAlignment=Alignment.Center){
                            val icon=when{p.title.contains("study",true)->Icons.Rounded.Book;p.title.contains("work",true)->Icons.Rounded.Work;else->Icons.Rounded.AutoAwesome}
                            Icon(icon,null,tint=if(active) Color(0xFF79B7FF) else SMuted,modifier=Modifier.size(23.dp))
                        }
                        Spacer(Modifier.width(13.dp))
                        Column(Modifier.weight(1f)){
                            Text(p.title,color=SText,fontSize=14.sp,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
                            Spacer(Modifier.height(5.dp))
                            Row(verticalAlignment=Alignment.CenterVertically){Icon(Icons.Rounded.Schedule,null,tint=SBright,modifier=Modifier.size(13.dp));Spacer(Modifier.width(5.dp));Text("${p.start} – ${p.end}",color=SMuted,fontSize=11.sp)}
                            Spacer(Modifier.height(5.dp))
                            Text(if(active) "ACTIVE" else "PAUSED",color=if(active) Color(0xFF61DDBB) else SMuted,fontSize=8.sp,fontFamily=SPixel)
                        }
                    }
                }
            }
            Spacer(Modifier.height(17.dp))
            Button(onClick={create()},modifier=Modifier.fillMaxWidth().height(56.dp).shadow(15.dp,CircleShape,ambientColor=Color(0xFF176BFF).copy(alpha=.35f)),shape=CircleShape,colors=ButtonDefaults.buttonColors(containerColor=Color(0xFF1557D9))){
                Icon(Icons.Rounded.Add,null,tint=Color.White,modifier=Modifier.size(23.dp));Spacer(Modifier.width(10.dp));Text("Create Schedule",color=Color.White,fontSize=15.sp,fontWeight=FontWeight.SemiBold)
            }
            Spacer(Modifier.height(24.dp))
        }
        }
    }
    if(editor) AlertDialog(onDismissRequest={editor=false},containerColor=Color(0xFF101E38),shape=RoundedCornerShape(26.dp),properties=DialogProperties(usePlatformDefaultWidth=false),modifier=Modifier.fillMaxWidth(.92f).border(1.dp,Color(0xFF355786).copy(alpha=.65f),RoundedCornerShape(26.dp)),
        title={Text(if(editingId==null) "Create Schedule" else "Edit Schedule",color=SText,fontSize=17.sp,fontWeight=FontWeight.SemiBold)},
        text={Column(verticalArrangement=Arrangement.spacedBy(13.dp)){
            Text(if(editingId==null) "Set up a new focus session." else "Update the details of this session.",color=SMuted,fontSize=12.sp)
            OutlinedTextField(value=title,onValueChange={title=it},label={Text("Schedule name")},placeholder={Text("e.g. Deep Work")},singleLine=true,shape=RoundedCornerShape(14.dp),colors=OutlinedTextFieldDefaults.colors(focusedTextColor=SText,unfocusedTextColor=SText,focusedBorderColor=SBright,unfocusedBorderColor=Color(0xFF496184),focusedLabelColor=SBright,unfocusedLabelColor=SMuted,focusedContainerColor=Color(0xFF142542),unfocusedContainerColor=Color(0xFF142542)))
            SchedulePickerRow("DATE",selectedDate.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy")),Icons.Rounded.CalendarMonth){
                val c=Calendar.getInstance().apply{set(selectedDate.year,selectedDate.monthValue-1,selectedDate.dayOfMonth)}
                DatePickerDialog(context,{_,y,m,d->selectedDate=LocalDate.of(y,m+1,d);month=YearMonth.from(selectedDate)},c.get(Calendar.YEAR),c.get(Calendar.MONTH),c.get(Calendar.DAY_OF_MONTH)).show()
            }
            SchedulePickerRow("START TIME",start,Icons.Rounded.Schedule){val p=start.split(":");TimePickerDialog(context,{_,h,m->start="%02d:%02d".format(h,m)},p[0].toInt(),p[1].toInt(),true).show()}
            SchedulePickerRow("END TIME",end,Icons.Rounded.Schedule){val p=end.split(":");TimePickerDialog(context,{_,h,m->end="%02d:%02d".format(h,m)},p[0].toInt(),p[1].toInt(),true).show()}
            if(error.isNotBlank()) Text(error,color=Color(0xFFFF8D8D),fontSize=11.sp)
        }},
        confirmButton={Button(onClick={
            val s=start.split(":").let{it[0].toInt()*60+it[1].toInt()};val e=end.split(":").let{it[0].toInt()*60+it[1].toInt()}
            when{title.isBlank()->error="Enter a schedule name.";e<=s->error="End time must be later than start time.";selectedDate.isBefore(LocalDate.now())->error="Choose today or a future date.";else->{
                val id=editingId;val i=if(id==null)-1 else plans.indexOfFirst{it.id==id}
                val item=FocusPlan(id?:System.currentTimeMillis(),title.trim(),selectedDate.toString(),start,end,if(i>=0) plans[i].enabled else true)
                if(i>=0) plans[i]=item else plans.add(item)
                persist();editor=false;error=""
            }}
        },shape=RoundedCornerShape(12.dp),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFF1D5ED8))){Text(if(editingId==null) "Create schedule" else "Save changes",color=Color.White,fontWeight=FontWeight.SemiBold)}},
        dismissButton={TextButton(onClick={editor=false}){Text("Cancel",color=SMuted)}}
    )
}

@Composable
private fun SchedulePickerRow(label:String,value:String,icon:androidx.compose.ui.graphics.vector.ImageVector,onClick:()->Unit){
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(Color(0xFF142542)).border(1.dp,Color(0xFF355786).copy(alpha=.7f),RoundedCornerShape(13.dp)).clickable(onClick=onClick).padding(horizontal=12.dp,vertical=11.dp),verticalAlignment=Alignment.CenterVertically){
        Icon(icon,null,tint=SBright,modifier=Modifier.size(19.dp));Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)){Text(label,color=SMuted,fontSize=8.sp,letterSpacing=1.sp);Spacer(Modifier.height(3.dp));Text(value,color=SText,fontSize=12.sp)}
        Icon(Icons.Rounded.ChevronRight,null,tint=SMuted,modifier=Modifier.size(18.dp))
    }
}
