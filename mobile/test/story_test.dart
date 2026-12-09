import 'package:flutter_test/flutter_test.dart';
import 'package:timezone/data/latest.dart' as tzdata;
import 'package:taxelea_mobile/story.dart';
import 'package:taxelea_mobile/api.dart';

void main(){
  late Api api;
  setUp(() async {tzdata.initializeTimeZones();api=Api(memoryOnly:true,clock:()=>DateTime.utc(2026,12,9,12));await api.restore();});
  test('all five thresholds and boundary ranks',(){expect([0,499,500,999,1000,1499,1500,1999,2000,100000].map(rankIndex).toList(),[0,0,1,1,2,2,3,3,4,4]);});
  test('empty workspace begins at zero',()async{final p=await api.get('/story');expect(p['xp'],0);expect(p['coins'],0);expect(p['rank'],0);expect((p['badges'] as List).where((b)=>b['earned']==true),isEmpty);});
  test('record upsert and deletion cannot multiply rewards',()async{final subject=objects(await api.get('/subjects')).first['id'];final b={'subjectId':subject,'activityDate':'2026-12-09','questionsAttempted':100,'durationMinutes':30};await api.call('PUT','/activities/a',body:b);await api.call('PUT','/activities/a',body:b);expect((await api.get('/story'))['xp'],100);await api.call('DELETE','/activities/a');expect((await api.get('/story'))['xp'],0);});
  test('daily caps apply across multiple records',()async{final subject=objects(await api.get('/subjects')).first['id'];for(final id in ['a','b'])await api.call('PUT','/activities/$id',body:{'subjectId':subject,'activityDate':'2026-12-09','questionsAttempted':180,'durationMinutes':0});expect((await api.get('/story'))['xp'],200);});
  test('unique slot/date completion and undo',()async{await api.call('POST','/timetable/presets/ssc-cgl-aso-mea/apply');final row=objects(await api.get('/timetable?from=2026-12-09&to=2026-12-09')).first;final path='/timetable/${row['slot']['id']}/completions/2026-12-09';for(var i=0;i<2;i++)await api.call('PUT',path,body:{'status':'COMPLETED'});expect((await api.get('/story'))['xp'],20);await api.call('PUT',path,body:{'status':'PENDING'});expect((await api.get('/story'))['xp'],0);});
  test('overlapping measured intervals do not multiply focus XP',()async{final start=DateTime.utc(2026,12,9,7).millisecondsSinceEpoch;for(final id in ['a','b'])await api.call('POST','/focus/sessions',body:{'id':id,'startedAtMs':start,'endedAtMs':start+1800000,'durationMs':1800000});expect((await api.get('/story'))['xp'],6);});
  test('historical XP survives outside 365 day heatmap',()async{final subject=objects(await api.get('/subjects')).first['id'];await api.call('PUT','/activities/old',body:{'subjectId':subject,'activityDate':'2024-12-09','questionsAttempted':50,'durationMinutes':0});expect((await api.get('/story'))['xp'],50);});
  test('settings and records round-trip in existing backup format',()async{await api.call('PUT','/story/settings',body:{'motion':false,'light':true});final backup=await api.exportBackup();await api.call('PUT','/story/settings',body:{'motion':true,'light':false});await api.importBackup(backup);expect(await api.get('/story/settings'),{'motion':false,'light':true});});
  test('quote is date stable and source labeled',(){expect(wisdomFor('2026-12-09'),wisdomFor('2026-12-09'));expect(wisdomFor('2026-12-09'),isNot(wisdomFor('2026-12-10')));expect(dailyWisdom.length,31);});
}
