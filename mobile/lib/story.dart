import 'dart:math' as math;

/// Pure, deterministic progression. Rewards are projections of durable records,
/// not click events; editing/deleting a record recalculates its contribution.
class StoryRank {
  final String name, chapter, narrative, trial, voice;
  final int threshold;
  const StoryRank(this.name,this.threshold,this.chapter,this.narrative,this.trial,this.voice);
}
const storyRanks = [
  StoryRank('Acolyte',0,'I · The Silent Torii','At the ruined shrine, a bell rings thirteen times without a hand to move it. A wounded fox carries the last spark of the Lantern Archive. Something in the fog is hunting her.','Earn 500 XP through real study to kindle the first lantern.','Hikari: If the bell rings again, do not answer it.'),
  StoryRank('Fox Cub',500,'II · The Ember Trail','The first lantern returns two of Hikari’s lost tails. The forest shifts under the influence of the Hollow Regent, who offers a shortcut to the archive in exchange for your journal.','Earn 1,000 XP to reveal the route to the Mirror Library.','Hikari: A road that asks you to forget your purpose is a trap.'),
  StoryRank('Kitsune',1000,'III · The Mirror Library','The recovered memories reveal that Hikari herself shattered the seal to save the archive from the Regent. Five tails awaken as you choose truth over comforting illusions.','Earn 1,500 XP; face difficult subjects and review mistakes along the way.','Hikari: I cannot undo what I did. But I can choose what I do next.'),
  StoryRank('Shrine Guard',1500,'IV · The Trial of Bells','Seven tails ignite as the Keeper opens the battlefield of bells. The Regent tries to turn every past failure into a reason to surrender. The final two tails remain sealed.','Earn 2,000 XP to enter the Dawn Archive. Use mocks and focus as training, not punishment.','The Keeper: The final gate recognizes the will to return, not a flawless record.'),
  StoryRank('Nine-Tails',2000,'V · The Dawn Archive','Hikari awakens as the nine-tailed guardian. Together you confront the Hollow Regent and restore the archive, but the real examination lies beyond its final door.','Continue training beyond the final gate. Daily quests and weekly trials remain available.','Hikari: Nine tails are not the end of strength. They are the promise to use it wisely.'),
];
const hikariForms = ['Ember Cub','Forest Scout','Mirror Mystic','Shrine Sentinel','Celestial Guardian'];
const hikariTails = [1,3,5,7,9];
const hikariPowers = ['Lantern Spark','Pathfinder Flame','Mirror Sight','Bellward Shield','Dawnfire'];
int tailCount(int xp)=>hikariTails[rankIndex(xp)];
/// Original fiction. Reading is independent of XP and cannot unlock ranks.
const chapterScenes = <List<(String,String)>>[
  [
    ('Narrator','Midnight. You cross the ruined torii as the shrine bell rings thirteen times. No wind. No bell keeper. A line of black feathers leads into the fog.'),
    ('Narrator','Something moves behind the gate. A tiny white fox stumbles out, clutching a glowing fragment in her mouth. The darkness behind her whispers your name.'),
    ('Hikari','Do not answer it. The Hollow Regent steals the memories of those who follow his voice. I am Hikari. This fragment is all that remains of the archive.'),
    ('Narrator','You shelter the wounded fox. Her single tail flickers like a candle. Four empty lanterns loom on the distant ridge, and the first is barely alive.'),
    ('Hollow Regent','Give me the journal, traveler. I can offer you every answer without a single night of training.'),
    ('Hikari','He cannot give you strength. Only you can build it. Let us light the first lantern with honest work. When I recover, I will show you the next path.'),
  ],
  [
    ('Narrator','The first lantern roars awake. Hikari rises into a ring of embers. Two lost tails return, and her once-fragile form becomes a swift forest scout.'),
    ('Hikari','I remember this trail! Stay close. The forest changes whenever we lose sight of the destination.'),
    ('Narrator','The mist divides into a hundred paths. Every sign promises an easier route. Only the trail marked by your actual journal remains stable.'),
    ('Hollow Regent','Why keep returning to these lessons? One bargain, and the gate will open.'),
    ('Hikari','He fears your consistency. Every time you come back to the path, his forest loses its hold. Keep moving.'),
    ('Narrator','The true path emerges. In its last puddle you see a reflection of Hikari with nine tails. She looks away before you can ask.'),
  ],
  [
    ('Narrator','At the Mirror Library, three tails become five. Hikari sees the memories hidden in every reflection. One mirror shows the night the archive fell.'),
    ('Archivist','The Regent could not break our seal. Someone opened it from within. Your companion knows who.'),
    ('Hikari','It was me. He threatened to erase the students’ memories. I shattered the seal to hide their knowledge inside the lanterns. I lost my tails and forgot most of what happened.'),
    ('Hollow Regent','See? Even your guide has failed. Why trust someone who made a mistake?'),
    ('Narrator','You refuse his easy verdict. The journal contains your own errors, corrections and lessons. Imperfection has never meant the end of a journey.'),
    ('Hikari','Then we will learn from mine, too. Take the mirror key. The trial of bells is waiting.'),
  ],
  [
    ('Narrator','The third restored lantern erupts into gold. Seven tails unfold behind Hikari; ceremonial armor forms around her shoulders. A fortress of suspended bells rises out of the mist.'),
    ('Keeper','Each bell holds a memory of a challenge. The Regent will try to convince you that failure makes every effort worthless. Listen to the evidence, not the fear.'),
    ('Hollow Regent','Remember every wrong answer? Every broken plan? I can make you forget all of it.'),
    ('Hikari','No. Those memories are part of what brought us here. We can correct a mistake without surrendering the person who made it.'),
    ('Narrator','The bells ring together. Hikari shields the journal as the last seal cracks. Beyond it, the Regent guards the final lantern himself.'),
    ('Keeper','Enter only when your journal holds 2,000 XP. Not because you must be perfect, but because every honest lesson has made the path real.'),
  ],
  [
    ('Narrator','The last lantern ignites. Nine tails sweep the darkness away; Hikari stands in the form the mirrors foretold. Her dawnfire exposes the Hollow Regent’s empty throne.'),
    ('Hollow Regent','If you reach the end, what will you become? What if all your training still ends in defeat?'),
    ('Hikari','Strength is not a guarantee of victory. It is the ability to meet the next challenge without abandoning yourself.'),
    ('Narrator','You open the journal. Its pages hold real lessons, not stolen answers. The archive awakens, and the Regent’s shadow dissolves into harmless feathers.'),
    ('Hikari','My power returned because you kept learning. Now the last door leads to your world. Your real examination is a new journey, not a verdict on your worth.'),
    ('Narrator','The guardian bows beside the restored torii. The five lanterns burn. Your journal has room for thousands more pages. The next dawn is yours.'),
  ],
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
