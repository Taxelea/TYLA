import 'package:flutter_test/flutter_test.dart';
import 'package:taxelea_mobile/domain.dart';
void main(){
 test('12-hour AM/PM display',(){expect(displayTime('08:00:00'),'8:00 AM');expect(displayTime('12:30'),'12:30 PM');expect(displayTime('00:00'),'12:00 AM');expect(displayTime('20:30'),'8:30 PM');});
 test('calendar day navigation across month',(){expect(dateKey(shiftDay(DateTime(2026,12,31),1)),'2027-01-01');});
 test('focus payload excludes private local fields',(){final p=sessionPayload({'id':'x','startedAtMs':0,'endedAtMs':60000,'durationMs':60000,'status':'COMPLETED','reason':'MANUAL_STOP','owner':'a','blockedPackage':'b'});expect(p.keys,sessionFields);expect(p.containsKey('owner'),false);});
 test('tier I scoring',(){final s=mockSections('TIER_I');for(final r in s){r['correct']=20;r['incorrect']=3;}expect(mainScore(s),15400);});
 test('tier II excludes computer marks',(){final s=mockSections('TIER_II');for(final r in s){r['correct']=r['questions'];}expect(mainScore(s),39000);});
 test('elapsed time display',(){expect(clockText(99000),'00:01:39');expect(durationText(35100000),'9h 45m');});
}
