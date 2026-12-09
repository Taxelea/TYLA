import 'dart:math' as math;
import 'package:flutter/material.dart';
import 'story.dart';

const shrineRed=Color(0xffff5a4f), shrineGold=Color(0xfff4b740), sakura=Color(0xffffb7c5);
const rankColors=[Color(0xffe9c6a0),sakura,shrineRed,shrineGold,Color(0xffb5a0ff)];

class CompanionArt extends StatefulWidget {
  final int rank;final bool motion;final double size;
  const CompanionArt({super.key,required this.rank,required this.motion,this.size=110});
  @override State<CompanionArt> createState()=>_CompanionArtState();
}
class _CompanionArtState extends State<CompanionArt> with SingleTickerProviderStateMixin {
  late final AnimationController controller=AnimationController(vsync:this,duration:const Duration(milliseconds:2600));
  void syncMotion(){final animate=widget.motion&&!MediaQuery.of(context).disableAnimations;if(animate){if(!controller.isAnimating)controller.repeat(reverse:true);}else{controller.stop();controller.value=0;}}
  @override void didChangeDependencies(){super.didChangeDependencies();syncMotion();}
  @override void didUpdateWidget(covariant CompanionArt oldWidget){super.didUpdateWidget(oldWidget);syncMotion();}
  @override void dispose(){controller.dispose();super.dispose();}
  @override Widget build(BuildContext context){
    final r=widget.rank.clamp(0,4).toInt();
    return Semantics(label:'Hikari, ${hikariForms[r]}, ${hikariTails[r]} tails',child:ClipRRect(borderRadius:BorderRadius.circular(16),child:SizedBox(width:widget.size,height:widget.size,child:AnimatedBuilder(animation:controller,child:Image.asset('assets/story/evolution_$r.webp',fit:BoxFit.contain,gaplessPlayback:true),builder:(context,child)=>Transform.scale(scale:1+.035*Curves.easeInOut.transform(controller.value),child:child)))));
  }
}
class HikariTailMeter extends StatelessWidget {
  final int rank;const HikariTailMeter({super.key,required this.rank});
  @override Widget build(BuildContext context)=>Semantics(label:'${hikariTails[rank]} of 9 tails restored',child:Row(mainAxisSize:MainAxisSize.min,children:[for(var i=0;i<9;i++)Padding(padding:const EdgeInsets.only(right:3),child:Icon(Icons.local_fire_department_rounded,size:15,color:i<hikariTails[rank]?shrineGold:Theme.of(context).colorScheme.outline))]));
}
class HikariEvolutionScreen extends StatelessWidget {
  final int rank;final bool motion;const HikariEvolutionScreen({super.key,required this.rank,required this.motion});
  @override Widget build(BuildContext context)=>Scaffold(appBar:AppBar(title:const Text('Hikari · Evolution')),body:SafeArea(child:ListView(padding:const EdgeInsets.all(16),children:[
    Text('${hikariTails[rank]} / 9 tails restored',style:Theme.of(context).textTheme.headlineSmall),const SizedBox(height:8),HikariTailMeter(rank:rank),const SizedBox(height:12),const Text('Each new chapter restores two lost tails. Forms unlock with academic XP; no rewards for replaying scenes.'),const SizedBox(height:12),
    for(var i=0;i<5;i++)Card(child:Padding(padding:const EdgeInsets.all(14),child:Column(crossAxisAlignment:CrossAxisAlignment.start,children:[
      Row(children:[Expanded(child:Text(hikariForms[i],style:Theme.of(context).textTheme.titleLarge)),Text(i==rank?'CURRENT':i<rank?'RESTORED':'PREVIEW',style:TextStyle(color:i<=rank?shrineGold:Theme.of(context).colorScheme.onSurfaceVariant,fontWeight:FontWeight.w600))]),
      const SizedBox(height:10),Center(child:CompanionArt(rank:i,motion:motion&&i==rank,size:220)),const SizedBox(height:8),HikariTailMeter(rank:i),const SizedBox(height:6),Text('${hikariTails[i]} tails · ${storyRanks[i].threshold} XP'),Text('Spirit ability: ${hikariPowers[i]}'),Text(storyRanks[i].chapter)
    ])))
  ])));
}
Future<void> showHikariAwakening(BuildContext context,int rank,bool motion) async {
  await showDialog<void>(context:context,builder:(ctx)=>AlertDialog(title:const Text('Hikari has awakened'),content:Column(mainAxisSize:MainAxisSize.min,children:[CompanionArt(rank:rank,motion:motion,size:180),const SizedBox(height:12),Text(hikariForms[rank],style:Theme.of(ctx).textTheme.titleLarge),const SizedBox(height:8),HikariTailMeter(rank:rank),Text('${hikariTails[rank]} tails restored'),Text(hikariPowers[rank])]),actions:[FilledButton(onPressed:()=>Navigator.pop(ctx),child:const Text('Continue journey'))]));
}
class ShrineCard extends StatelessWidget {
  final Map<String,dynamic> progress; final bool motion; final VoidCallback open; final String buttonLabel;
  const ShrineCard({super.key,required this.progress,required this.motion,required this.open,this.buttonLabel='Open story mode'});
  @override Widget build(BuildContext context){final xp=(progress['xp'] as int?)??0,r=rankIndex(xp),rank=storyRanks[r],last=r==storyRanks.length-1;final next=last?rank.threshold+500*((xp-rank.threshold)~/500+1):storyRanks[r+1].threshold;final base=last?next-500:rank.threshold;
    return Card(clipBehavior:Clip.antiAlias,child:Padding(padding:const EdgeInsets.all(14),child:Column(crossAxisAlignment:CrossAxisAlignment.stretch,children:[Row(crossAxisAlignment:CrossAxisAlignment.center,children:[CompanionArt(rank:r,motion:motion,size:100),const SizedBox(width:12),Expanded(child:Column(crossAxisAlignment:CrossAxisAlignment.start,children:[Text('INARI CHRONICLES',style:Theme.of(context).textTheme.labelSmall?.copyWith(letterSpacing:1.6,color:Theme.of(context).colorScheme.primary)),Text(rank.name,style:Theme.of(context).textTheme.headlineSmall?.copyWith(fontWeight:FontWeight.w800)),Text('${hikariForms[r]} · ${hikariTails[r]} tails'),const SizedBox(height:4),HikariTailMeter(rank:r),const SizedBox(height:4),Text('Level ${xp~/500+1} • ${progress['coins']??0} shrine coins'),const SizedBox(height:8),TweenAnimationBuilder<double>(tween:Tween(end:((xp-base)/(next-base)).clamp(0.0,1.0).toDouble()),duration:motion?const Duration(milliseconds:600):Duration.zero,builder:(context,value,_)=>LinearProgressIndicator(value:value,color:shrineGold)),const SizedBox(height:4),Text('$xp / $next XP',style:Theme.of(context).textTheme.bodySmall)]))]),const SizedBox(height:12),Text(rank.chapter,style:const TextStyle(fontWeight:FontWeight.w700)),Text(rank.voice,style:Theme.of(context).textTheme.bodyMedium),const SizedBox(height:8),FilledButton.tonalIcon(onPressed:open,icon:const Icon(Icons.auto_stories_outlined),label:Text(buttonLabel))])));
  }
}
class WisdomCard extends StatelessWidget {
  final Map<String,dynamic> progress;
  const WisdomCard({super.key,required this.progress});
  @override Widget build(BuildContext context)=>Card(child:Padding(padding:const EdgeInsets.all(16),child:Column(crossAxisAlignment:CrossAxisAlignment.start,children:[Row(children:[Icon(Icons.format_quote,color:Theme.of(context).colorScheme.primary),const SizedBox(width:8),const Text('Daily wisdom',style:TextStyle(fontWeight:FontWeight.bold))]),const SizedBox(height:8),Text('“${progress['quote']??''}”',style:Theme.of(context).textTheme.titleMedium),const SizedBox(height:6),Text('${progress['quoteSource']??''}',style:Theme.of(context).textTheme.bodySmall),if((progress['quoteReflection'] as String? ?? '').isNotEmpty)...[const SizedBox(height:12),const Text('Shrine reflection',style:TextStyle(fontWeight:FontWeight.w600)),const SizedBox(height:4),Text(progress['quoteReflection'] as String)]])));
}
class QuestPanel extends StatelessWidget {
  final List<dynamic> quests;final String title;
  const QuestPanel({super.key,required this.quests,required this.title});
  @override Widget build(BuildContext context){return Card(child:Padding(padding:const EdgeInsets.all(16),child:Column(crossAxisAlignment:CrossAxisAlignment.stretch,children:[Text(title,style:Theme.of(context).textTheme.titleMedium?.copyWith(fontWeight:FontWeight.bold)),const SizedBox(height:6),for(final q in quests)...[const SizedBox(height:10),Row(children:[Expanded(child:Text('${q['title']}')),Text(q['target']==0?'Not scheduled':'${q['value']} / ${q['target']} ${q['unit']}'),if(q['target']>0&&q['value']>=q['target'])const Padding(padding:EdgeInsets.only(left:6),child:Icon(Icons.check_circle,color:shrineGold,size:18))]),const SizedBox(height:5),LinearProgressIndicator(value:q['target']>0?((q['value'] as num)/(q['target'] as num)).clamp(0.0,1.0).toDouble():0,color:shrineGold)]])));}
}
/// Chapter reader is intentionally separate from study rewards. Reading or
/// replaying a scene never changes XP or academic records.
class ChapterReader extends StatefulWidget {
  final int rank;final bool motion;
  const ChapterReader({super.key,required this.rank,required this.motion});
  @override State<ChapterReader> createState()=>_ChapterReaderState();
}
class _ChapterReaderState extends State<ChapterReader>{
  int page=0;
  @override Widget build(BuildContext context){
    final rank=storyRanks[widget.rank];
    final scenes=chapterScenes[widget.rank];
    final scene=scenes[page];
    final colors=Theme.of(context).colorScheme;
    return Scaffold(appBar:AppBar(title:Text(rank.name),actions:[Padding(padding:const EdgeInsets.symmetric(horizontal:16),child:Center(child:Text('${page+1} / ${scenes.length}')))]),
      body:SafeArea(child:Center(child:ConstrainedBox(constraints:const BoxConstraints(maxWidth:520),child:Padding(padding:const EdgeInsets.all(24),child:Column(crossAxisAlignment:CrossAxisAlignment.stretch,children:[
        LinearProgressIndicator(value:(page+1)/scenes.length,color:shrineGold,minHeight:3),
        const SizedBox(height:20),
        Expanded(child:ListView(children:[
          Text(rank.chapter.toUpperCase(),style:Theme.of(context).textTheme.labelMedium?.copyWith(color:colors.primary,letterSpacing:1.3)),
          const SizedBox(height:18),Center(child:CompanionArt(rank:widget.rank,motion:widget.motion,size:210)),const SizedBox(height:8),Center(child:HikariTailMeter(rank:widget.rank)),
          const SizedBox(height:24),
          Text(scene.$1,style:Theme.of(context).textTheme.titleMedium?.copyWith(fontWeight:FontWeight.w700,color:colors.primary)),
          const SizedBox(height:12),
          AnimatedSwitcher(duration:widget.motion&&!MediaQuery.of(context).disableAnimations?const Duration(milliseconds:180):Duration.zero,child:Text(scene.$2,key:ValueKey(page),style:Theme.of(context).textTheme.headlineSmall?.copyWith(fontSize:21,height:1.55,fontWeight:FontWeight.w500))),
          if(page==scenes.length-1)...[const SizedBox(height:24),Text(rank.trial,style:Theme.of(context).textTheme.bodyMedium?.copyWith(color:colors.onSurfaceVariant))]
        ])),
        const SizedBox(height:16),
        Row(children:[if(page>0)...[OutlinedButton(onPressed:()=>setState(()=>page--),child:const Text('Back')),const SizedBox(width:12)],Expanded(child:FilledButton(onPressed:(){if(page==scenes.length-1){Navigator.pop(context);}else{setState(()=>page++);}},child:Text(page==scenes.length-1?'Return to journey':'Continue')))])
      ]))))));
  }
}

class StoryScreen extends StatefulWidget {
  final Map<String,dynamic> progress;final bool motion,light;final Future<void> Function(bool,bool) saveSettings;
  const StoryScreen({super.key,required this.progress,required this.motion,required this.light,required this.saveSettings});
  @override State<StoryScreen> createState()=>_StoryScreenState();
}
class _StoryScreenState extends State<StoryScreen>{
  late bool motion=widget.motion,light=widget.light;bool saving=false;int section=0;
  Future<void> settings(bool m,bool l)async{if(saving)return;setState(()=>saving=true);try{await widget.saveSettings(m,l);if(mounted)setState((){motion=m;light=l;});}catch(e){if(mounted)ScaffoldMessenger.of(context).showSnackBar(SnackBar(content:Text('$e')));}finally{if(mounted)setState(()=>saving=false);}}
  void read(int i){Navigator.of(context).push(MaterialPageRoute<void>(builder:(_)=>ChapterReader(rank:i,motion:motion)));}
  Widget surface(BuildContext context,List<Widget> children)=>Card(child:Padding(padding:const EdgeInsets.all(16),child:Column(crossAxisAlignment:CrossAxisAlignment.stretch,children:children)));
  @override Widget build(BuildContext context){
    final p=widget.progress,xp=(p['xp'] as int?)??0,r=rankIndex(xp),rank=storyRanks[r],colors=Theme.of(context).colorScheme;final badges=(p['badges'] as List?)??[];
    final sections=<Widget>[
      Column(crossAxisAlignment:CrossAxisAlignment.stretch,children:[
        surface(context,[
          Text('VOLUME I / THE FIVE LANTERNS',style:Theme.of(context).textTheme.labelSmall?.copyWith(letterSpacing:1.4,color:colors.onSurfaceVariant)),
          const SizedBox(height:12),Center(child:CompanionArt(rank:r,motion:motion,size:220)),const SizedBox(height:8),Center(child:HikariTailMeter(rank:r)),const SizedBox(height:6),Center(child:Text('${hikariForms[r]} · ${hikariTails[r]} tails',style:Theme.of(context).textTheme.titleMedium)),TextButton(onPressed:()=>Navigator.of(context).push(MaterialPageRoute<void>(builder:(_)=>HikariEvolutionScreen(rank:r,motion:motion))),child:const Text('View evolution gallery')),const SizedBox(height:12),
          Text(rank.chapter,style:Theme.of(context).textTheme.headlineSmall?.copyWith(fontWeight:FontWeight.w700,letterSpacing:-.6)),const SizedBox(height:8),
          Text(rank.voice,style:Theme.of(context).textTheme.bodyMedium?.copyWith(height:1.5,color:colors.onSurfaceVariant)),const SizedBox(height:16),
          FilledButton.icon(onPressed:()=>read(r),icon:const Icon(Icons.auto_stories_outlined),label:Text(r==0?'Begin chapter I':'Read current chapter'))
        ]),
        const SizedBox(height:16),
        Text('The five lanterns',style:Theme.of(context).textTheme.titleLarge?.copyWith(fontWeight:FontWeight.w600)),const SizedBox(height:8),
        for(var i=0;i<storyRanks.length;i++)Card(child:ListTile(contentPadding:const EdgeInsets.symmetric(horizontal:12,vertical:7),leading:i<=r?CompanionArt(rank:i,motion:false,size:48):SizedBox(width:48,height:48,child:Icon(Icons.lock_outline,color:colors.onSurfaceVariant)),title:Text(storyRanks[i].chapter,style:const TextStyle(fontWeight:FontWeight.w600)),subtitle:Text('${storyRanks[i].name} · ${hikariTails[i]} tails · ${storyRanks[i].threshold} XP'),trailing:i<=r?const Icon(Icons.chevron_right):const Icon(Icons.lock_outline,size:18),onTap:i<=r?()=>read(i):null)),
        const SizedBox(height:12),WisdomCard(progress:p),
      ]),
      Column(crossAxisAlignment:CrossAxisAlignment.stretch,children:[QuestPanel(quests:(p['quests'] as List?)??[],title:'Daily shrine quests'),QuestPanel(quests:(p['weekly'] as List?)??[],title:'Weekly trial · Monday–Sunday'),surface(context,[Text('How XP works',style:Theme.of(context).textTheme.titleMedium),const SizedBox(height:8),const Text('1 XP per question (max 200/day) · 1 per 5 verified focus minutes · 20 per completed slot (max 12/day) · 100 per mock (max 2/day). XP and badges are calculated from saved records. Reading chapters does not grant XP.')])]),
      Column(crossAxisAlignment:CrossAxisAlignment.stretch,children:[Text('${badges.where((b)=>b['earned']==true).length} / ${badges.length} unlocked',style:Theme.of(context).textTheme.titleLarge),const SizedBox(height:8),for(final b in badges)Card(child:ListTile(leading:Icon(b['earned']==true?Icons.workspace_premium:Icons.lock_outline,color:b['earned']==true?shrineGold:null),title:Text('${b['title']}'),subtitle:Text('${b['detail']}${b['earned']==true?'\n${b['message']}\n— ${b['source']}${(b['reflection'] as String? ?? '').isNotEmpty?'\n\nShrine reflection: ${b['reflection']}':''}':''}')))])
    ];
    return Scaffold(appBar:AppBar(title:const Text('Inari Chronicles'),actions:[IconButton(tooltip:'Story preferences',icon:const Icon(Icons.tune),onPressed:()=>showModalBottomSheet<void>(context:context,builder:(sheet)=>StatefulBuilder(builder:(sheet,update)=>SafeArea(child:Column(mainAxisSize:MainAxisSize.min,children:[SwitchListTile(title:const Text('Animated companion & sakura'),value:motion,onChanged:saving?null:(v)async{await settings(v,light);if(sheet.mounted)update((){});}),SwitchListTile(title:const Text('Light shrine theme'),value:light,onChanged:saving?null:(v)async{await settings(motion,v);if(sheet.mounted)update((){});})])))))]),
      body:Stack(children:[if(motion&&!MediaQuery.of(context).disableAnimations)const Positioned.fill(child:IgnorePointer(child:PetalField())),SafeArea(child:Column(children:[
        Padding(padding:const EdgeInsets.fromLTRB(16,8,16,12),child:Column(crossAxisAlignment:CrossAxisAlignment.stretch,children:[
          Row(children:[Expanded(child:Text(rank.name,style:Theme.of(context).textTheme.titleLarge?.copyWith(fontWeight:FontWeight.w700))),Text('$xp XP  ·  ${p['coins']??0} coins',style:Theme.of(context).textTheme.labelMedium?.copyWith(color:colors.onSurfaceVariant))]),
          const SizedBox(height:8),LinearProgressIndicator(value:(xp%500)/500,color:shrineGold,minHeight:4),const SizedBox(height:16),
          SegmentedButton<int>(showSelectedIcon:false,segments:const [ButtonSegment(value:0,label:Text('Story')),ButtonSegment(value:1,label:Text('Quests')),ButtonSegment(value:2,label:Text('Achievements'))],selected:{section},onSelectionChanged:(v)=>setState(()=>section=v.first))
        ])),Expanded(child:ListView(key:ValueKey(section),padding:const EdgeInsets.fromLTRB(16,0,16,20),children:[sections[section]]))
      ]))]));
  }
}
class PetalField extends StatefulWidget {const PetalField({super.key});@override State<PetalField> createState()=>_PetalFieldState();}
class _PetalFieldState extends State<PetalField> with SingleTickerProviderStateMixin {late final AnimationController controller=AnimationController(vsync:this,duration:const Duration(seconds:16))..repeat();@override void dispose(){controller.dispose();super.dispose();}@override Widget build(BuildContext context)=>RepaintBoundary(child:CustomPaint(painter:_Petals(controller),size:Size.infinite));}
class _Petals extends CustomPainter {
  final Animation<double> animation;_Petals(this.animation):super(repaint:animation);
  @override void paint(Canvas canvas,Size size){final t=animation.value;final paint=Paint()..color=sakura.withValues(alpha:0.24);for(var i=0;i<14;i++){final y=((t*(1+i%3)+i*0.173)%1)*size.height;final x=(((i*0.618)%1)+0.04*math.sin(t*math.pi*2+i))*size.width;canvas.save();canvas.translate(x,y);canvas.rotate(t*math.pi*2+i);canvas.drawOval(Rect.fromCenter(center:Offset.zero,width:8+i%4,height:4+i%3),paint);canvas.restore();}}
  @override bool shouldRepaint(covariant _Petals oldDelegate)=>false;
}
