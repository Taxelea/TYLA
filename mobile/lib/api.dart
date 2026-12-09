import 'dart:async';
import 'dart:convert';
import 'dart:math' as math;
import 'package:sqflite/sqflite.dart';
import 'package:timezone/timezone.dart' as tz;
import 'package:uuid/uuid.dart';
import 'domain.dart';
import 'story.dart';

typedef Json = Map<String, dynamic>;
Json object(dynamic value) => Map<String,dynamic>.from(value as Map);
List<Json> objects(dynamic value) => (value as List).map(object).toList();
class ApiError implements Exception {
  final int status; final String message;
  ApiError(this.status,this.message);
  @override String toString()=>message;
}
/// Local repository. Keeps the existing screen contract, without HTTP or JWT.
/// One versioned SQLite row is committed atomically for each mutation.
class Api {
  Api({this.memoryOnly=false, DateTime Function()? clock}):clock=clock??DateTime.now;
  final bool memoryOnly; final DateTime Function() clock;
  Database? _db; Json _data={}; Future<void> _queue=Future.value();
  static const collections=['subjects','slots','activities','goals','completions','sessions','mocks','mistakes'];
  static const zone='Asia/Kolkata';
  String get _today {final d=tz.TZDateTime.from(clock(),tz.getLocation(zone));return dateKey(d);}
  static Json _fresh()=>{'version':1,'profile':{'id':const Uuid().v4(),'displayName':'Student','timezone':zone},for(final c in collections)c:<String,dynamic>{}};
  Future<bool> restore() async {
    if(!memoryOnly){_db=await openDatabase('${await getDatabasesPath()}/taxelea_offline.db',version:1,onCreate:(db,_)=>db.execute('CREATE TABLE workspace (id INTEGER PRIMARY KEY CHECK(id=1), payload TEXT NOT NULL)'));final rows=await _db!.query('workspace',where:'id=1');if(rows.isNotEmpty){_data=object(jsonDecode(rows.first['payload'] as String));return true;}}
    _data=_fresh(); for(final name in ['Mathematics','GK/GS','English','Reasoning','Revision','Mock Tests']){_subject(name);} await _persist(); return true;
  }
  Future<void> _persist() async {if(_db!=null)await _db!.insert('workspace',{'id':1,'payload':jsonEncode(_data)},conflictAlgorithm:ConflictAlgorithm.replace);}
  Json _map(String name)=>_data[name] as Map<String,dynamic>;
  List<Json> _rows(String name)=>_map(name).values.map(object).toList();
  Future<void> close()=>_db?.close()??Future.value();
  Future<dynamic> get(String path)=>call('GET',path);
  Future<dynamic> call(String method,String path,{Json? body}) {
    final c=Completer<dynamic>();
    _queue=_queue.then((_)async{final before=jsonEncode(_data);try{final result=_dispatch(method,Uri.parse(path),body??{});if(method!='GET')await _persist();c.complete(result==null?null:jsonDecode(jsonEncode(result)));}catch(e,s){_data=object(jsonDecode(before));c.completeError(e,s);}});
    return c.future;
  }
  void _require(bool ok,String message){if(!ok)throw ApiError(400,message);}
  String _id()=>const Uuid().v4();
  int _num(Json row,String key)=>(row[key] as num?)?.toInt()??0;
  int _sum(Iterable<Json> rows,String key)=>rows.fold(0,(a,r)=>a+_num(r,key));
  bool _range(String d,String from,String to)=>d.compareTo(from)>=0&&d.compareTo(to)<=0;
  List<Json> _between(String name,String field,String from,String to)=>_rows(name).where((r)=>_range(r[field] as String,from,to)).toList();
  List<Json> _page(List<Json> rows,Map<String,String> q,String field){rows.sort((a,b){final c=(b[field] as String).compareTo(a[field] as String);return c!=0?c:'${a['id']}'.compareTo('${b['id']}');});return rows.skip(int.tryParse(q['offset']??'')??0).take(int.tryParse(q['limit']??'')??50).toList();}
  int _minutes(String t){final p=t.split(':');return int.parse(p[0])*60+int.parse(p[1]);}
  List<Json> _slots(String date)=>_rows('slots').where((s)=>s['weekday']==DateTime.parse(date).weekday&&_range(date,s['validFrom'],s['validUntil']??'9999-12-31')).toList()..sort((a,b)=>('${a['startTime']}').compareTo('${b['startTime']}'));
  List<Json> _occurrences(String from,String to){final out=<Json>[];for(var d=DateTime.parse(from);dateKey(d).compareTo(to)<=0;d=shiftDay(d,1)){final key=dateKey(d);for(final s in _slots(key)){out.add({'date':key,'slot':s,'status':_map('completions')['${s['id']}:$key']??'PENDING'});}}return out;}
  void _checkSlot(Json s){_require(_map('subjects').containsKey(s['subjectId']),'Unknown subject');_require(s['weekday'] is int&&s['weekday']>=1&&s['weekday']<=7&&_minutes(s['startTime'])<_minutes(s['endTime']),'Invalid timetable slot');for(final old in _rows('slots')){if(old['weekday']!=s['weekday']||_minutes(old['startTime'])>=_minutes(s['endTime'])||_minutes(s['startTime'])>=_minutes(old['endTime']))continue;final first=[old['validFrom'] as String,s['validFrom'] as String]..sort();final last=[old['validUntil'] as String? ??'9999-12-31',s['validUntil'] as String? ??'9999-12-31']..sort();final d=DateTime.parse(first.last);final occurrence=shiftDay(d,((s['weekday'] as int)-d.weekday+7)%7);_require(dateKey(occurrence).compareTo(last.first)>0,'Overlapping timetable: ${old['title']}');}}
  Json _addSlot(Json b){final s={...b,'id':_id(),'validFrom':b['validFrom']??_today,'title':b['title']??'Study','activityType':b['activityType']??'GENERAL','targetQuestions':b['targetQuestions']??0};_checkSlot(s);_map('slots')[s['id'] as String]=s;return s;}
  String _subject(String name){for(final s in _rows('subjects')){if('${s['name']}'.toLowerCase()==name.toLowerCase())return s['id'] as String;}final id=_id();_map('subjects')[id]={'id':id,'name':name};return id;}
  static List<Json> presetBlocks(){const weekdays=[['Mathematics','Maths lecture','LECTURE','08:00','10:00',0],['GK/GS','GK/GS lecture','LECTURE','10:30','12:30',0],['English','English lecture','LECTURE','13:00','14:00',0],['Mathematics','Maths PYQs and practice','PRACTICE','15:00','16:30',50],['GK/GS','GK/GS MCQs and recall','PRACTICE','16:45','17:45',40],['English','English PYQs and practice','PRACTICE','18:00','18:45',30],['Reasoning','Reasoning timed practice','PRACTICE','19:00','20:00',40],['Revision','Error log and revision','REVISION','20:30','21:00',0]];const sunday=[['Mock Tests','Timed mock / sectional test','MOCK','08:00','09:00',0],['Mock Tests','Mock analysis and error log','ANALYSIS','09:30','11:00',0],['Revision','Weekly revision and next-week planning','REVISION','16:00','17:00',0]];return [for(int day=1;day<=7;day++)for(final r in day==7?sunday:weekdays){'weekday':day,'subject':r[0],'title':r[1],'activityType':r[2],'startTime':r[3],'endTime':r[4],'targetQuestions':r[5]}];}
  Json _daily(String date){final a=_between('activities','activityDate',date,date),s=_occurrences(date,date);return {'questionsAttempted':_sum(a,'questionsAttempted'),'loggedMinutes':_sum(a,'durationMinutes'),'plannedMinutes':s.fold<int>(0,(n,r)=>n+_minutes(r['slot']['endTime'])-_minutes(r['slot']['startTime'])),'plannedQuestions':s.fold<int>(0,(n,r)=>n+(r['slot']['targetQuestions'] as int)),'plannedSlots':s.length,'completedSlots':s.where((r)=>r['status']=='COMPLETED').length,'goal':_map('goals')[date]};}
  Json _contributions(String metric,String from,String to,{bool lifetime=false}){
    final totals=<String,Json>{};Json at(String d)=>totals.putIfAbsent(d,()=>{'date':d,'questionsAttempted':0,'manualMinutes':0,'focusMillis':0,'mocksCompleted':0});
    for(final a in _rows('activities')){final d=a['activityDate'] as String;if(d.compareTo(to)>0)continue;final t=at(d);t['questionsAttempted']+=_num(a,'questionsAttempted');t['manualMinutes']+=_num(a,'durationMinutes');}
    for(final m in _rows('mocks')){final d=m['testDate'] as String;if(d.compareTo(to)<=0)at(d)['mocksCompleted']+=1;}
    final location=tz.getLocation(zone);final endDay=DateTime.parse(to);final cutoff=math.min(clock().millisecondsSinceEpoch,tz.TZDateTime(location,endDay.year,endDay.month,endDay.day+1).millisecondsSinceEpoch);
    final spans=_rows('sessions')..sort((a,b)=>_num(a,'startedAtMs').compareTo(_num(b,'startedAtMs')));int? start;int end=0;
    void allocate(int a,int b){while(a<b){final d=tz.TZDateTime.fromMillisecondsSinceEpoch(location,a);final next=math.min(b,tz.TZDateTime(location,d.year,d.month,d.day+1).millisecondsSinceEpoch);at(dateKey(d))['focusMillis']+=next-a;a=next;}}
    for(final r in spans){final a=_num(r,'startedAtMs'),b=math.min(_num(r,'endedAtMs'),cutoff);if(a>=b)continue;if(start==null){start=a;end=b;}else if(a<=end){end=math.max(end,b);}else{allocate(start,end);start=a;end=b;}}
    if(start!=null)allocate(start,end);
    int level(Json t){final q=_num(t,'questionsAttempted'),f=_num(t,'focusMillis'),m=math.min(4,_num(t,'mocksCompleted'));final ql=q==0?0:q<25?1:q<50?2:q<100?3:4,fl=f<60000?0:f<3600000?1:f<10800000?2:f<21600000?3:4;return switch(metric){'QUESTIONS'=>ql,'FOCUS'=>fl,'MOCKS'=>m,_=>math.max(m,math.max(ql,fl))};}
    int run=0,best=0;String? last;final keys=totals.keys.toList()..sort();for(final d in keys){if(level(totals[d]!)==0)continue;run=last!=null&&dateKey(shiftDay(DateTime.parse(last),1))==d?run+1:1;best=math.max(best,run);last=d;}final yesterday=dateKey(shiftDay(DateTime.parse(to),-1));final current=last==to||(to==_today&&last==yesterday)?run:0;
    if(lifetime)return {'days':[for(final d in keys) {...totals[d]!, 'level':level(totals[d]!)}],'streak':{'current':current,'longest':best}};
    final days=<Json>[];for(var d=DateTime.parse(from);dateKey(d).compareTo(to)<=0;d=shiftDay(d,1)){final t=at(dateKey(d));days.add({...t,'level':level(t),'active':level(t)>0});}return {'days':days,'streak':{'current':current,'longest':best,'lastActiveDate':last},'activeDays':days.where((d)=>d['active']==true).length};
  }
  Json _score(Iterable<Json> sections){final s=sections.toList();final correct=_sum(s,'correct'),wrong=_sum(s,'incorrect'),q=_sum(s,'questions');final score=s.fold<int>(0,(n,r)=>n+_num(r,'correct')*_num(r,'correctMarkCents')-_num(r,'incorrect')*_num(r,'wrongPenaltyCents'));final max=s.fold<int>(0,(n,r)=>n+_num(r,'questions')*_num(r,'correctMarkCents'));return {'marksCents':score,'maximumCents':max,'correct':correct,'incorrect':wrong,'attempted':correct+wrong,'unattempted':q-correct-wrong,'accuracy':correct+wrong==0?null:correct*100/(correct+wrong),'percentage':max==0?null:score*100/max};}
  Json _mock(Json r){final sections=objects(r['sections']);return {'header':{...r}..remove('sections'),'sections':sections,'result':{'main':_score(sections.where((s)=>s['qualifying']!=true)),'qualifying':_score(sections.where((s)=>s['qualifying']==true))}};}
  Json _analytics(List<Json> records){records.sort((a,b){final c='${a['testDate']}'.compareTo('${b['testDate']}');return c!=0?c:'${a['id']}'.compareTo('${b['id']}');});final sections=records.expand((r)=>objects(r['sections'])).toList();final names=sections.map((s)=>s['subject'] as String).toSet();final stats={for(final n in names)n:_score(sections.where((s)=>s['subject']==n))};final ranked=stats.entries.where((e)=>e.key!='COMPUTER'&&e.value['accuracy']!=null).toList()..sort((a,b)=>(a.value['accuracy'] as num).compareTo(b.value['accuracy'] as num));return {'mockCount':records.length,'aggregate':_score(sections.where((s)=>s['qualifying']!=true)),'subjects':stats,'weakestSubject':ranked.isEmpty?null:ranked.first.key,'trend':[for(final r in records){'date':r['testDate'],..._score(objects(r['sections']).where((s)=>s['qualifying']!=true))}]};}
  dynamic _dispatch(String method,Uri uri,Json b){final p=uri.pathSegments,q=uri.queryParameters;final from=q['from']??dateKey(shiftDay(DateTime.parse(_today),-364)),to=q['to']??_today;final path=uri.path;final get=method=='GET';
    if(path=='/story') {
      final c=_contributions('COMBINED',_today,_today,lifetime:true), marks=<String,int>{};
      for(final entry in _map('completions').entries){if(entry.value!='COMPLETED')continue;final sep=entry.key.lastIndexOf(':');if(sep<0)continue;final day=entry.key.substring(sep+1),slot=entry.key.substring(0,sep);if(day.compareTo(_today)>0||!_slots(day).any((r)=>r['id']==slot))continue;marks.update(day,(n)=>n+1,ifAbsent:()=>1);}
      return storyProgress(days:objects(c['days']),completions:marks,mocks:_rows('mocks'),daily:_daily(_today),today:_today,longest:c['streak']['longest'] as int,current:c['streak']['current'] as int,reviewed:_rows('mistakes').where((m)=>m['reviewed']==true).length);
    }
    if(path=='/story/settings'){if(get)return {'motion':true,'light':false,...(_data['storySettings'] is Map?object(_data['storySettings']):<String,dynamic>{})};_require(b['motion'] is bool&&b['light'] is bool,'Invalid story settings');return _data['storySettings']={'motion':b['motion'],'light':b['light']};}
    if(path=='/users/me')return _data['profile'];
    if(path=='/subjects'){if(get)return _rows('subjects');final name='${b['name']??''}'.trim();_require(name.isNotEmpty,'Enter a subject');final id=_subject(name);return _map('subjects')[id];}
    if(path=='/timetable/presets/ssc-cgl-aso-mea')return {'blocks':presetBlocks()};
    if(path=='/timetable/presets/ssc-cgl-aso-mea/apply'){final valid=b['validFrom']??_today;for(final r in presetBlocks()){_addSlot({...r,'subjectId':_subject(r['subject'] as String),'validFrom':valid});}return null;}
    if(path=='/timetable')return get?_occurrences(from,to):_addSlot(b);
    if(p.length==4&&p[0]=='timetable'&&p[2]=='completions'){_require(p[3].compareTo(_today)<=0&&_slots(p[3]).any((s)=>s['id']==p[1]),'No eligible session');final key='${p[1]}:${p[3]}';if(b['status']=='PENDING')_map('completions').remove(key);else _map('completions')[key]=b['status'];return null;}
    if(p.length==3&&p[0]=='timetable'&&p[2]=='retire'){final s=object(_map('slots')[p[1]]);final until=b['validUntil'] as String;_require(until.compareTo(_today)>=0&&until.compareTo(s['validFrom'] as String)>=0,'Cannot rewrite past schedule or retire before its start');_map('slots')[p[1]]={...s,'validUntil':until};return null;}
    if(p.length==2&&p[0]=='goals'){_map('goals')[p[1]]=b;return b;}
    if(p.length==3&&p[0]=='academic'&&p[1]=='daily')return _daily(p[2]);
    if(path=='/activities')return _page(_between('activities','activityDate',from,to),q,'activityDate');
    if(p.length==2&&p[0]=='activities'){if(method=='DELETE'){_map('activities').remove(p[1]);return null;}if(get)return _map('activities')[p[1]];_require(_map('subjects').containsKey(b['subjectId'])&&('${b['activityDate']}').compareTo(_today)<=0,'Invalid activity');final n=_num(b,'questionsAttempted'),m=_num(b,'durationMinutes');_require(n>=0&&m>=0&&(n+m>0)&&(b['correctAnswers']==null||(_num(b,'correctAnswers')>=0&&_num(b,'correctAnswers')<=n)),'Invalid activity counts');return _map('activities')[p[1]]={...b,'id':p[1]};}
    if(path=='/focus/sessions'){_require(b['id'] is String&&_num(b,'endedAtMs')>=_num(b,'startedAtMs'),'Invalid focus session');_map('sessions')[b['id'] as String]=b;return b;}
    if(path=='/contributions')return _contributions(q['metric']??'COMBINED',from,to);
    if(path=='/mocks')return _page(_between('mocks','testDate',from,to),q,'testDate').map(_mock).toList();
    if(path=='/mocks/analytics')return _analytics(_between('mocks','testDate',from,to).where((r)=>r['preset']==(q['preset']??'TIER_I')).toList());
    if(path=='/mocks/mistake-summary'){final valid=_between('mocks','testDate',from,to).map((m)=>m['id']).toSet();final groups=<String,Json>{};for(final m in _rows('mistakes').where((r)=>valid.contains(r['mockId']))){final key='${m['subject']}:${m['topic']}';final a=groups.putIfAbsent(key,()=>{'subject':m['subject'],'topic':m['topic'],'loggedErrors':0,'unreviewedErrors':0});a['loggedErrors']+=1;if(m['reviewed']!=true)a['unreviewedErrors']+=1;}return groups.values.toList()..sort((a,b)=>_num(b,'unreviewedErrors').compareTo(_num(a,'unreviewedErrors')));}
    if(p.length==2&&p[0]=='mocks'){if(method=='DELETE'){_map('mocks').remove(p[1]);_map('mistakes').removeWhere((_,r)=>r['mockId']==p[1]);return null;}if(get)return _mock(object(_map('mocks')[p[1]]));final sections=objects(b['sections']);_require(['TIER_I','TIER_II'].contains(b['preset'])&&'${b['testDate']}'.compareTo(_today)<=0,'Invalid mock');final rules=mockSections(b['preset'] as String);_require(sections.length==rules.length,'Missing sections');for(final rule in rules){final matches=sections.where((r)=>r['subject']==rule['subject']).toList();_require(matches.length==1,'Invalid section');final s=matches.single;_require(['questions','correctMarkCents','wrongPenaltyCents','qualifying'].every((k)=>s[k]==rule[k])&&_num(s,'correct')>=0&&_num(s,'incorrect')>=0&&_num(s,'correct')+_num(s,'incorrect')<=_num(s,'questions'),'Invalid score');}final row={...b,'id':p[1]};_map('mocks')[p[1]]=row;return _mock(row);}
    if(p.length>=3&&p[0]=='mocks'&&p[2]=='mistakes'){_require(_map('mocks').containsKey(p[1]),'Unknown mock');if(get)return _rows('mistakes').where((r)=>r['mockId']==p[1]).toList();if(p.length==4){if(method=='DELETE'){_map('mistakes').remove(p[3]);return null;}return _map('mistakes')[p[3]]={...b,'id':p[3],'mockId':p[1]};}}
    throw ApiError(404,'Unsupported local operation: $method $path');
  }
  Future<String> exportBackup() async {await _queue;return jsonEncode(_data);}
  Future<void> importBackup(String raw) async {await _queue;final incoming=object(jsonDecode(raw));_require(incoming['version']==1&&incoming['profile'] is Map,'Unsupported backup format');for(final c in collections){_require(incoming[c] is Map,'Missing backup collection: $c');if(c!='completions')_require((incoming[c] as Map).values.every((x)=>x is Map),'Invalid backup records');}final previous=_data;incoming['profile']=previous['profile'];_data=incoming;try{_contributions('COMBINED',_today,_today);_daily(_today);_analytics(_rows('mocks'));await _persist();}catch(e){_data=previous;rethrow;}}
}
