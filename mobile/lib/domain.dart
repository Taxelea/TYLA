import 'package:timezone/timezone.dart' as tz;
import 'api.dart';
String dateKey(DateTime d) => '${d.year.toString().padLeft(4,'0')}-${d.month.toString().padLeft(2,'0')}-${d.day.toString().padLeft(2,'0')}';
DateTime todayIn(String zone) { final d=tz.TZDateTime.now(tz.getLocation(zone)); return DateTime(d.year,d.month,d.day); }
DateTime shiftDay(DateTime d,int days)=>DateTime(d.year,d.month,d.day+days);
String durationText(num millis) { final mins=millis~/60000; return '${mins~/60}h ${mins%60}m'; }
String clockText(num millis) { final s=millis~/1000; return [s~/3600,s~/60%60,s%60].map((v)=>v.toString().padLeft(2,'0')).join(':'); }
String displayTime(String time) { final p=time.split(':'); final h=int.parse(p[0]); return '${h%12==0?12:h%12}:${p[1]} ${h<12?'AM':'PM'}'; }
String marks(dynamic cents)=>cents==null?'—':((cents as num)/100).toStringAsFixed(cents%100==0?0:2);
String percent(dynamic value)=>value==null?'—':'${(value as num).toStringAsFixed(1)}%';
const sessionFields=['id','startedAtMs','endedAtMs','durationMs','status','reason'];
Json sessionPayload(Json local)=>{for(final key in sessionFields) key:local[key]};
List<Json> mockSections(String preset) {
  final tier2=preset=='TIER_II';
  final counts=tier2?{'MATHEMATICS':30,'REASONING':30,'GK_GS':25,'ENGLISH':45,'COMPUTER':20}:{'MATHEMATICS':25,'REASONING':25,'GK_GS':25,'ENGLISH':25};
  return counts.entries.map((e)=><String,dynamic>{'subject':e.key,'questions':e.value,'correct':0,'incorrect':0,'correctMarkCents':tier2?300:200,'wrongPenaltyCents':tier2?100:50,'qualifying':e.key=='COMPUTER'}).toList();
}
int mainScore(List<Json> sections)=>sections.where((s)=>s['qualifying']==false).fold<int>(0,(a,s)=>a+(s['correct'] as int)*(s['correctMarkCents'] as int)-(s['incorrect'] as int)*(s['wrongPenaltyCents'] as int));
