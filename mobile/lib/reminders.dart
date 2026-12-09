import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:timezone/timezone.dart' as tz;
import 'api.dart';
import 'domain.dart';

class ReminderBridge {
  static const channel=MethodChannel('com.taxelea/local');
  Future<List<Json>> list() async=>objects(jsonDecode((await channel.invokeMethod<String>('reminders'))??'[]'));
  Future<void> save(Json r)=>channel.invokeMethod<void>('saveReminder',{'json':jsonEncode(r)});
  Future<void> delete(int id)=>channel.invokeMethod<void>('deleteReminder',{'id':id});
  Future<bool> allowed() async=>(await channel.invokeMethod<bool>('notificationsAllowed'))??false;
  Future<void> request()=>channel.invokeMethod<void>('requestNotifications');
  Future<void> settings()=>channel.invokeMethod<void>('notificationSettings');
  Future<void> test()=>channel.invokeMethod<void>('testReminder');
  Future<bool?> exportFile(String json)=>channel.invokeMethod<bool>('exportBackup',{'json':json});
  Future<String?> importFile()=>channel.invokeMethod<String>('importBackup');
}
/// Stable reserved IDs make reinstalling the default reminder set idempotent.
List<Json> defaultReminders(DateTime today) {
  final rows=<Json>[];int id=1000;
  for(final b in Api.presetBlocks()){
    final date=shiftDay(today,((b['weekday'] as int)-today.weekday+7)%7);
    final parts=(b['startTime'] as String).split(':');
    final lead=b['activityType']=='REVISION'?10:15;
    final when=DateTime(date.year,date.month,date.day,int.parse(parts[0]),int.parse(parts[1])).subtract(Duration(minutes:lead));
    rows.add({'id':id++,'title':b['title'],'body':'Starts at ${displayTime(b['startTime'] as String)}. Get ready for your study session.','date':dateKey(when),'time':'${when.hour.toString().padLeft(2,'0')}:${when.minute.toString().padLeft(2,'0')}','repeat':'WEEKLY','type':b['activityType'],'subject':b['subject'],'enabled':true});
  }
  rows.add({'id':1099,'title':'Daily study check-in','body':'Review your goals, record today’s work and check your streak.','date':dateKey(today),'time':'21:30','repeat':'DAILY','type':'STREAK','enabled':true});return rows;
}
class ReminderScreen extends StatefulWidget {const ReminderScreen({super.key});@override State<ReminderScreen> createState()=>_ReminderScreenState();}
class _ReminderScreenState extends State<ReminderScreen> with WidgetsBindingObserver {
  final bridge=ReminderBridge();List<Json> rows=[];bool busy=false,allowed=false;String? error;
  DateTime get today=>todayIn(Api.zone);
  @override void initState(){super.initState();WidgetsBinding.instance.addObserver(this);load();}
  @override void dispose(){WidgetsBinding.instance.removeObserver(this);super.dispose();}
  @override void didChangeAppLifecycleState(AppLifecycleState state){if(state==AppLifecycleState.resumed&&!busy)load();}
  Future<void> work(Future<void> Function() f) async {if(busy||!mounted)return;setState((){busy=true;error=null;});try{await f();rows=await bridge.list();allowed=await bridge.allowed();}catch(e){error=e.toString();}finally{if(mounted)setState(()=>busy=false);}}
  Future<void> load()=>work(()async{});
  Future<void> edit([Json? old]) async {final data=await showDialog<Json>(context:context,builder:(_)=>ReminderEditor(today:today,old:old));if(data==null||!mounted)return;final used=rows.map((r)=>r['id']).toSet();int id=2000;while(used.contains(id))id++;await work(()=>bridge.save({...data,'id':old?['id']??id}));}
  Future<void> install() async {final yes=await showDialog<bool>(context:context,builder:(ctx)=>AlertDialog(title:const Text('Install SSC CGL reminders?'),content:const Text('Adds missing standard Mon–Sat and Sunday reminders, plus a daily 9:30 PM check-in. Existing reminders are kept. Custom timetable changes do not automatically change these reminders.'),actions:[TextButton(onPressed:()=>Navigator.pop(ctx,false),child:const Text('Cancel')),FilledButton(onPressed:()=>Navigator.pop(ctx,true),child:const Text('Install'))]));if(yes==true)await work(()async{final ids=rows.map((r)=>r['id']).toSet();for(final r in defaultReminders(today)){if(!ids.contains(r['id']))await bridge.save(r);}});}
  @override Widget build(BuildContext context)=>Scaffold(appBar:AppBar(title:const Text('Notification builder')),body:SafeArea(child:ListView(padding:const EdgeInsets.all(16),children:[if(busy)const LinearProgressIndicator(),if(error!=null)Text(error!,style:const TextStyle(color:Colors.redAccent)),const Text('Reminders run on this device in IST. Android may deliver them late due to battery optimization. Force-stopping the app can stop reminders until reopened.'),const SizedBox(height:12),if(!allowed)...[const Text('Notifications are disabled.'),FilledButton(onPressed:busy?null:()=>work(bridge.request),child:const Text('Allow notifications')),OutlinedButton(onPressed:busy?null:()=>work(bridge.settings),child:const Text('Open Android settings'))],OutlinedButton(onPressed:busy?null:()=>work(bridge.test),child:const Text('Send test notification')),OutlinedButton(onPressed:busy?null:install,child:const Text('Install SSC CGL reminders')),FilledButton(onPressed:busy?null:()=>edit(),child:const Text('+ Create reminder')),for(final r in rows)Card(child:Column(children:[SwitchListTile(value:r['enabled']==true,onChanged:busy?null:(v)=>work(()=>bridge.save({...r,'enabled':v})),title:Text('${r['title']}'),subtitle:Text('${r['type']} • ${r['repeat']} • ${displayTime(r['time'])} IST\n${r['date']} • ${r['body']}')),Row(mainAxisAlignment:MainAxisAlignment.end,children:[TextButton(onPressed:busy?null:()=>edit(r),child:const Text('Edit')),TextButton(onPressed:busy?null:()=>work(()=>bridge.delete(r['id'] as int)),child:const Text('Delete'))])]))])));
}
class ReminderEditor extends StatefulWidget {final DateTime today;final Json? old;const ReminderEditor({super.key,required this.today,this.old});@override State<ReminderEditor> createState()=>_ReminderEditorState();}
class _ReminderEditorState extends State<ReminderEditor>{
  late TextEditingController title,body,subject;late DateTime date;late TimeOfDay time;late String repeat,type;late bool enabled;String? error;
  @override void initState(){super.initState();final r=widget.old;title=TextEditingController(text:r?['title']??'');body=TextEditingController(text:r?['body']??'');subject=TextEditingController(text:r?['subject']??'');date=r==null?widget.today:DateTime.parse(r['date']);final t=(r?['time']??'08:00').toString().split(':');time=TimeOfDay(hour:int.parse(t[0]),minute:int.parse(t[1]));repeat=r?['repeat']??'ONCE';type=r?['type']??'CUSTOM';enabled=r?['enabled']??true;}
  @override void dispose(){title.dispose();body.dispose();subject.dispose();super.dispose();}
  String get raw=>'${time.hour.toString().padLeft(2,'0')}:${time.minute.toString().padLeft(2,'0')}';
  void save(){final instant=tz.TZDateTime(tz.getLocation(Api.zone),date.year,date.month,date.day,time.hour,time.minute);if(title.text.trim().isEmpty||(enabled&&repeat=='ONCE'&&!instant.isAfter(DateTime.now()))){setState(()=>error='Enter a title and choose a future time for one-time reminders.');return;}Navigator.pop(context,{'title':title.text.trim(),'body':body.text,'subject':subject.text.trim(),'date':dateKey(date),'time':raw,'type':type,'repeat':repeat,'enabled':enabled});}
  @override Widget build(BuildContext context)=>AlertDialog(title:const Text('Build reminder'),content:SingleChildScrollView(child:Column(mainAxisSize:MainAxisSize.min,children:[TextField(controller:title,maxLength:100,decoration:const InputDecoration(labelText:'Title')),TextField(controller:body,maxLength:500,maxLines:3,decoration:const InputDecoration(labelText:'Message')),TextField(controller:subject,maxLength:100,decoration:const InputDecoration(labelText:'Subject (optional)')),DropdownButton<String>(value:type,isExpanded:true,items:['CUSTOM','LECTURE','PRACTICE','REVISION','MOCK','ANALYSIS','STREAK','FOCUS','GOAL'].map((x)=>DropdownMenuItem(value:x,child:Text(x))).toList(),onChanged:(x){if(x!=null)setState(()=>type=x);}),DropdownButton<String>(value:repeat,isExpanded:true,items:['ONCE','DAILY','WEEKLY'].map((x)=>DropdownMenuItem(value:x,child:Text(x))).toList(),onChanged:(x){if(x!=null)setState(()=>repeat=x);}),ListTile(title:const Text('Start date'),trailing:Text(dateKey(date)),onTap:()async{final d=await showDatePicker(context:context,initialDate:date,firstDate:DateTime(2000),lastDate:DateTime(2100));if(d!=null&&mounted)setState(()=>date=d);}),ListTile(title:const Text('Time (IST)'),trailing:Text(displayTime(raw)),onTap:()async{final t=await showTimePicker(context:context,initialTime:time,builder:(ctx,child)=>MediaQuery(data:MediaQuery.of(ctx).copyWith(alwaysUse24HourFormat:false),child:child!));if(t!=null&&mounted)setState(()=>time=t);}),SwitchListTile(value:enabled,onChanged:(v)=>setState(()=>enabled=v),title:const Text('Enabled')),if(error!=null)Text(error!,style:const TextStyle(color:Colors.redAccent))])),actions:[TextButton(onPressed:()=>Navigator.pop(context),child:const Text('Cancel')),FilledButton(onPressed:save,child:const Text('Save'))]);
}
