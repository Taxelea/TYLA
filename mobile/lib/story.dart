import 'dart:math' as math;

/// Pure, deterministic progression. Rewards are projections of durable records,
/// not click events; editing/deleting a record recalculates its contribution.
class StoryRank {
  final String name, chapter, narrative, trial, voice;
  final int threshold;
  const StoryRank(this.name,this.threshold,this.chapter,this.narrative,this.trial,this.voice);
}
const storyRanks = [
  StoryRank('Acolyte',0,'I · The Silent Torii','In a forgotten valley, the Lantern Archive has gone dark. You enter its gates with an empty journal. A small fox spirit, Hikari, offers a pact: every honest lesson will light a lantern. The first gate opens only through your own effort.','Begin the journey: complete a study session, log questions or finish a timetable task.','Hikari: Even a tiny flame can guide a traveler.'),
  StoryRank('Fox Cub',500,'II · The Ember Trail','The first lantern burns. Hikari leads you into a forest where the Mist of Distraction turns paths into circles. Your daily rituals mark the true route. A wrong turn is not defeat; return to the path and keep walking.','Reach 1,000 XP to restore the next lantern.','Hikari: Return to the trail, one deliberate step at a time.'),
  StoryRank('Kitsune',1000,'III · The Mirror Library','Beyond the forest stands a library of mirrors. Each mistaken answer becomes a reflection you can study. The Archivist asks you to face your errors instead of hiding them. Knowledge, not luck, unlocks the doors.','Reach 1,500 XP; practice and review your mistakes.','The Archivist: A corrected mistake is a key, not a scar.'),
  StoryRank('Shrine Guard',1500,'IV · The Trial of Bells','The great shrine bell has fallen silent. The Keeper challenges you with a trial of endurance: measured focus, careful practice and mock battles. Hikari stands beside you, but only your own decisions can ring the bell.','Reach 2,000 XP and complete the fifth gate.','The Keeper: Protect your attention as fiercely as your ambition.'),
  StoryRank('Nine-Tails',2000,'V · The Dawn Archive','The five lanterns unite and the archive wakes. Hikari reveals the path beyond the shrine: your real examination. You have earned a new title, not the end of training. Each future dawn is another page in your legend.','Continue earning XP, complete daily quests and defeat weekly trials.','Hikari: The gates are open. Your journey continues.'),
];
int rankIndex(int xp){var index=0;for(var i=0;i<storyRanks.length;i++){if(xp>=storyRanks[i].threshold)index=i;}return index;}
int _n(Map<String,dynamic> row,String key)=>(row[key] as num?)?.toInt()??0;
int _limit(int n,int max)=>n.clamp(0,max).toInt();

/// Brief attributed translations and explicitly original dialogue.
/// Reflections are TAXELEA's interpretation, not additional canon dialogue.
const kamogawaWisdom = ('Not everyone who works hard is rewarded. However, all those who succeed have worked hard!','Genji Kamogawa · Hajime no Ippo · Round 378 (translation)');
const ippoWisdom = ('What does it feel like to be strong?','Ippo Makunouchi · Hajime no Ippo · central question (publisher wording)');
const blackbeardWisdom = ("People's dreams are never over!",'Marshall D. Teach (Blackbeard) · One Piece · Ch. 225');
const kaidoWisdom = ('Only Haki can transcend all!','Kaido · One Piece · Ch. 1047 (translation variant)');
const jinbeWisdom = ('Remember what you still have.','Jinbe · One Piece · Ch. 590');
const zoroWisdom = ("Scars on the back are a swordsman's shame.",'Roronoa Zoro · One Piece · Ch. 51 / Ep. 24');
const wisdomReflections = <String,String>{
  'Genji Kamogawa · Hajime no Ippo · Round 378 (translation)':'Effort does not promise a rank, but mastery cannot be built without it. Study deliberately, review errors and rest enough to return stronger.',
  'Ippo Makunouchi · Hajime no Ippo · central question (publisher wording)':'Is strength a score, a streak, or the ability to face your limits and learn? Let the answer grow with your training.',
  'Marshall D. Teach (Blackbeard) · One Piece · Ch. 225':'A dream can survive ridicule and setbacks. Keep your ambition, without mistaking the character’s methods for virtues.',
  'Kaido · One Piece · Ch. 1047 (translation variant)':'In the story, Haki expresses willpower. In study, tools and talent help, but disciplined practice is what makes them useful.',
  'Jinbe · One Piece · Ch. 590':'After a disappointing mock, remember the knowledge, time and opportunities you still possess. Use them to rebuild.',
  'Roronoa Zoro · One Piece · Ch. 51 / Ep. 24':'Face the difficult topic instead of avoiding it. Acknowledging weakness takes courage; rest and asking for help are not failures.',
};
const dailyWisdom = <(String,String)>[
  kamogawaWisdom,
  ippoWisdom,
  blackbeardWisdom,
  kaidoWisdom,
  jinbeWisdom,
  zoroWisdom,
  ('A crew becomes strong by keeping its promises to one another. Keep yours to yourself.','Original · Adventure'),
  ('Small drills build the strength that big moments demand.','Original · Training arc'),
  ('There is no shortcut through a mountain; there is only the next step.','Original · Training arc'),
  ('Let the tide turn. Your direction is still yours to choose.','Original · Adventure'),
  ('Rest is part of training. Return with a clearer mind.','Original · Training arc'),
  ('The lantern does not ask how fast you came; it asks whether you returned.','Original · Inari story'),
  ('Win this round of attention before thinking about the whole fight.','Original · Boxing training'),
  ('A map is useful only when you take the first step.','Original · Adventure'),
  ('One difficult question can teach more than ten easy victories.','Original · Inari story'),
  ('Practice until your confidence has evidence.','Original · Training arc'),
  ('The horizon is not a deadline; it is a direction.','Original · Adventure'),
  ('A quiet morning can be the beginning of a great arc.','Original · Inari story'),
  ('The next round begins with the breath you take now.','Original · Boxing training'),
  ('Do not mistake speed for mastery.','Original · Training arc'),
  ('The sea is wide enough for a second attempt.','Original · Adventure'),
  ('Each revision repairs a small piece of the bridge.','Original · Inari story'),
  ('Train your habits, not just your hopes.','Original · Boxing training'),
  ('A goal is a compass, not a chain.','Original · Adventure'),
  ('Your rival is the version of yourself that refuses to learn.','Original · Training arc'),
  ('The lanterns remember steady footsteps.','Original · Inari story'),
  ('A strong foundation is built in rounds nobody sees.','Original · Boxing training'),
  ('Every completed task is another sail unfurled.','Original · Adventure'),
  ('Seek understanding before seeking a perfect score.','Original · Training arc'),
  ('The shrine opens for effort, not perfection.','Original · Inari story'),
  ('Begin again. The road is still waiting.','Original · Inari story'),
];
(String,String) wisdomFor(String date){final d=DateTime.parse(date);final day=DateTime.utc(d.year,d.month,d.day).difference(DateTime.utc(2020)).inDays;return dailyWisdom[day%dailyWisdom.length];}

/// All daily aggregates include lifetime data. Timetable marks are unique slot/date pairs.
Map<String,dynamic> storyProgress({required List<Map<String,dynamic>> days,required Map<String,int> completions,required List<Map<String,dynamic>> mocks,required Map<String,dynamic> daily,required String today,required int longest,required int reviewed,required int current}){
  int xp=0,questions=0,focus=0,mockCount=0,completed=0,weekMinutes=0,weekQuestions=0,weekMocks=0;
  final byDate={for(final d in days)d['date'] as String:d};
  final date=DateTime.parse(today);final monday=DateTime.utc(date.year,date.month,date.day-date.weekday+1);
  final first='${monday.year.toString().padLeft(4,'0')}-${monday.month.toString().padLeft(2,'0')}-${monday.day.toString().padLeft(2,'0')}';
  final allDates={...byDate.keys,...completions.keys};
  for(final day in allDates){if(day.compareTo(today)>0)continue;final d=byDate[day]??<String,dynamic>{};final q=math.max(0,_n(d,'questionsAttempted')),f=math.max(0,_n(d,'focusMillis')),m=math.max(0,_n(d,'mocksCompleted')),c=math.max(0,completions[day]??0);
    questions+=q;focus+=f;mockCount+=m;completed+=c;
    xp+=_limit(q,200)+_limit(f~/300000,288)+20*_limit(c,12)+100*_limit(m,2);
    if(day.compareTo(first)>=0){weekMinutes+=f~/60000;weekQuestions+=q;weekMocks+=m;}
  }
  int bestTierI=0;for(final m in mocks){if(m['preset']=='TIER_I'&&(m['testDate'] as String).compareTo(today)<=0){final sections=(m['sections'] as List).cast<Map>();int score=0;for(final s in sections){if(s['qualifying']!=true)score+=(s['correct'] as num).toInt()*200-(s['incorrect'] as num).toInt()*50;}bestTierI=math.max(bestTierI,score);}}
  final t=byDate[today]??<String,dynamic>{};final todayMinutes=_n(t,'focusMillis')~/60000;
  final goal=daily['goal'] is Map?Map<String,dynamic>.from(daily['goal'] as Map):<String,dynamic>{};
  final questionTarget=math.max(0,goal.containsKey('targetQuestions')?_n(goal,'targetQuestions'):_n(daily,'plannedSlots')>0?_n(daily,'plannedQuestions'):50);
  final focusTarget=math.max(0,goal.containsKey('targetMinutes')?_n(goal,'targetMinutes'):_n(daily,'plannedSlots')>0?_n(daily,'plannedMinutes'):25);
  final badges=<Map<String,dynamic>>[];
  void badge(String id,String title,String detail,bool earned,String message,{String source='Original · Inari story'}){badges.add({'id':id,'title':title,'detail':detail,'earned':earned,'message':message,'source':source,'reflection':wisdomReflections[source]??''});}
  badge('first','First Flame','Record your first measured focus minute',focus>=60000,ippoWisdom.$1,source:ippoWisdom.$2);
  badge('7day','Seven Lanterns','7-day longest streak',longest>=7,kamogawaWisdom.$1,source:kamogawaWisdom.$2);
  badge('30day','Moon Guardian','30-day longest streak',longest>=30,'The moon has crossed the shrine; you kept returning.');
  badge('1000q','Thousand Scrolls','1,000 questions attempted',questions>=1000,'A thousand small lessons have become a library.');
  badge('100h','Iron Focus','100 measured focus hours',focus>=360000000,kaidoWisdom.$1,source:kaidoWisdom.$2);
  badge('mock150','The Bell Ringer','Tier I mock score of 150+',bestTierI>=15000,kamogawaWisdom.$1,source:kamogawaWisdom.$2);
  badge('10mock','Trial Veteran','10 mock tests logged',mockCount>=10,zoroWisdom.$1,source:zoroWisdom.$2);
  badge('review10','Mirror Keeper','Review 10 mistakes',reviewed>=10,jinbeWisdom.$1,source:jinbeWisdom.$2);
  badge('50tasks','Ritual Keeper','Complete 50 timetable occurrences',completed>=50,'The shrine remembers each completed ritual.');
  badge('nine','Nine-Tails','Reach 2,000 XP',xp>=2000,blackbeardWisdom.$1,source:blackbeardWisdom.$2);
  final quote=wisdomFor(today);
  return {'xp':xp,'coins':xp~/5,'rank':rankIndex(xp),'currentStreak':current,'badges':badges,'quote':quote.$1,'quoteSource':quote.$2,'quoteReflection':wisdomReflections[quote.$2]??'','date':today,'quests':[{'title':'Question scrolls','value':_n(t,'questionsAttempted'),'target':questionTarget,'unit':'questions'},{'title':'Focus ritual','value':todayMinutes,'target':focusTarget,'unit':'min'},{'title':'Daily timetable','value':_n(daily,'completedSlots'),'target':_n(daily,'plannedSlots'),'unit':'sessions'}], 'weekly':[{'title':'Focus endurance','value':weekMinutes,'target':150,'unit':'min'},{'title':'Scroll collection','value':weekQuestions,'target':250,'unit':'questions'},{'title':'Mock trial','value':weekMocks,'target':1,'unit':'mock'}]};
}
