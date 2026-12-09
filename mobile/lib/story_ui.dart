import 'dart:math' as math;
import 'package:flutter/material.dart';
import 'story.dart';

const shrineRed=Color(0xffff5a4f), shrineGold=Color(0xfff4b740), sakura=Color(0xffffb7c5);
const rankColors=[Color(0xffe9c6a0),sakura,shrineRed,shrineGold,Color(0xffb5a0ff)];

class CompanionArt extends StatelessWidget {
  final int rank; final bool motion; final double size;
  const CompanionArt({super.key,required this.rank,required this.motion,this.size=110});
  @override Widget build(BuildContext context){final r=rank.clamp(0,4).toInt();final animate=motion&&!MediaQuery.of(context).disableAnimations;
    return Semantics(label:'Hikari, ${storyRanks[r].name} companion',child:ClipRRect(borderRadius:BorderRadius.circular(18),child:Image.asset('assets/story/rank_$r.${animate?'gif':'png'}',width:size,height:size,fit:BoxFit.cover,gaplessPlayback:true)));}
}
class ShrineCard extends StatelessWidget {
  final Map<String,dynamic> progress; final bool motion; final VoidCallback open; final String buttonLabel;
  const ShrineCard({super.key,required this.progress,required this.motion,required this.open,this.buttonLabel='Open story mode'});
  @override Widget build(BuildContext context){final xp=(progress['xp'] as int?)??0,r=rankIndex(xp),rank=storyRanks[r],last=r==storyRanks.length-1;final next=last?rank.threshold+500*((xp-rank.threshold)~/500+1):storyRanks[r+1].threshold;final base=last?next-500:rank.threshold;
    return Card(clipBehavior:Clip.antiAlias,child:Padding(padding:const EdgeInsets.all(14),child:Column(crossAxisAlignment:CrossAxisAlignment.stretch,children:[Row(crossAxisAlignment:CrossAxisAlignment.center,children:[CompanionArt(rank:r,motion:motion,size:100),const SizedBox(width:12),Expanded(child:Column(crossAxisAlignment:CrossAxisAlignment.start,children:[Text('INARI CHRONICLES',style:Theme.of(context).textTheme.labelSmall?.copyWith(letterSpacing:1.6,color:Theme.of(context).colorScheme.primary)),Text(rank.name,style:Theme.of(context).textTheme.headlineSmall?.copyWith(fontWeight:FontWeight.w800)),Text('Level ${xp~/500+1} • ${progress['coins']??0} shrine coins'),const SizedBox(height:8),TweenAnimationBuilder<double>(tween:Tween(end:((xp-base)/(next-base)).clamp(0.0,1.0).toDouble()),duration:motion?const Duration(milliseconds:600):Duration.zero,builder:(context,value,_)=>LinearProgressIndicator(value:value,color:shrineGold)),const SizedBox(height:4),Text('$xp / $next XP',style:Theme.of(context).textTheme.bodySmall)]))]),const SizedBox(height:12),Text(rank.chapter,style:const TextStyle(fontWeight:FontWeight.w700)),Text(rank.voice,style:Theme.of(context).textTheme.bodyMedium),const SizedBox(height:8),FilledButton.tonalIcon(onPressed:open,icon:const Icon(Icons.auto_stories_outlined),label:Text(buttonLabel))])));
  }
}
class WisdomCard extends StatelessWidget {
  final Map<String,dynamic> progress;
  const WisdomCard({super.key,required this.progress});
  @override Widget build(BuildContext context)=>Card(child:Padding(padding:const EdgeInsets.all(16),child:Column(crossAxisAlignment:CrossAxisAlignment.start,children:[Row(children:[Icon(Icons.format_quote,color:Theme.of(context).colorScheme.primary),const SizedBox(width:8),const Text('Daily wisdom',style:TextStyle(fontWeight:FontWeight.bold))]),const SizedBox(height:8),Text('“${progress['quote']??''}”',style:Theme.of(context).textTheme.titleMedium),const SizedBox(height:6),Text('${progress['quoteSource']??''}',style:Theme.of(context).textTheme.bodySmall)])));
}
class QuestPanel extends StatelessWidget {
  final List<dynamic> quests;final String title;
  const QuestPanel({super.key,required this.quests,required this.title});
  @override Widget build(BuildContext context){return Card(child:Padding(padding:const EdgeInsets.all(16),child:Column(crossAxisAlignment:CrossAxisAlignment.stretch,children:[Text(title,style:Theme.of(context).textTheme.titleMedium?.copyWith(fontWeight:FontWeight.bold)),const SizedBox(height:6),for(final q in quests)...[const SizedBox(height:10),Row(children:[Expanded(child:Text('${q['title']}')),Text(q['target']==0?'Not scheduled':'${q['value']} / ${q['target']} ${q['unit']}'),if(q['target']>0&&q['value']>=q['target'])const Padding(padding:EdgeInsets.only(left:6),child:Icon(Icons.check_circle,color:shrineGold,size:18))]),const SizedBox(height:5),LinearProgressIndicator(value:q['target']>0?((q['value'] as num)/(q['target'] as num)).clamp(0.0,1.0).toDouble():0,color:shrineGold)]])));}
}
class StoryScreen extends StatefulWidget {
  final Map<String,dynamic> progress;final bool motion,light;final Future<void> Function(bool,bool) saveSettings;
  const StoryScreen({super.key,required this.progress,required this.motion,required this.light,required this.saveSettings});
  @override State<StoryScreen> createState()=>_StoryScreenState();
}
class _StoryScreenState extends State<StoryScreen> {
  late bool motion=widget.motion,light=widget.light;bool saving=false;
  Future<void> settings(bool m,bool l)async{if(saving)return;setState(()=>saving=true);try{await widget.saveSettings(m,l);if(mounted)setState((){motion=m;light=l;});}catch(e){if(mounted)ScaffoldMessenger.of(context).showSnackBar(SnackBar(content:Text('$e')));}finally{if(mounted)setState(()=>saving=false);}}
  @override Widget build(BuildContext context){final p=widget.progress,xp=(p['xp'] as int?)??0,r=rankIndex(xp);final badges=(p['badges'] as List?)??[];return Scaffold(appBar:AppBar(title:const Text('Inari Chronicles')),body:Stack(children:[if(motion&&!MediaQuery.of(context).disableAnimations)const Positioned.fill(child:IgnorePointer(child:PetalField())),SafeArea(child:ListView(padding:const EdgeInsets.all(16),children:[ShrineCard(progress:p,motion:motion,buttonLabel:'Talk to Hikari',open:()=>ScaffoldMessenger.of(context).showSnackBar(SnackBar(content:Text(storyRanks[r].voice)))),WisdomCard(progress:p),QuestPanel(quests:(p['quests'] as List?)??[],title:'Daily shrine quests'),QuestPanel(quests:(p['weekly'] as List?)??[],title:'Weekly trial · Monday–Sunday'),Text('The five lanterns',style:Theme.of(context).textTheme.headlineSmall),for(var i=0;i<storyRanks.length;i++)Card(child:Padding(padding:const EdgeInsets.all(12),child:Column(crossAxisAlignment:CrossAxisAlignment.start,children:[Row(children:[if(i<=r)CompanionArt(rank:i,motion:motion&&i==r,size:66)else Container(width:66,height:66,decoration:BoxDecoration(color:Theme.of(context).colorScheme.surfaceContainerHighest,borderRadius:BorderRadius.circular(14)),child:const Icon(Icons.lock_outline)),const SizedBox(width:12),Expanded(child:Column(crossAxisAlignment:CrossAxisAlignment.start,children:[Text(storyRanks[i].name,style:Theme.of(context).textTheme.titleMedium?.copyWith(fontWeight:FontWeight.w700)),Text('${storyRanks[i].threshold} XP · ${i<=r?'Unlocked':'Locked'}'),Text(storyRanks[i].chapter)]))]),if(i<=r)...[const SizedBox(height:12),Text(storyRanks[i].narrative),const SizedBox(height:6),Text(storyRanks[i].trial,style:const TextStyle(fontWeight:FontWeight.w600))]]))),const SizedBox(height:12),Text('Achievements · ${badges.where((b)=>b['earned']==true).length}/${badges.length}',style:Theme.of(context).textTheme.headlineSmall),for(final b in badges)Card(child:ListTile(leading:Icon(b['earned']==true?Icons.workspace_premium:Icons.lock_outline,color:b['earned']==true?shrineGold:null),title:Text('${b['title']}'),subtitle:Text('${b['detail']}${b['earned']==true?'\n${b['message']}\n— ${b['source']}':''}'))),Card(child:Column(children:[SwitchListTile(title:const Text('Animated companion & sakura'),subtitle:const Text('Turn off to reduce motion and battery use.'),value:motion,onChanged:saving?null:(v)=>settings(v,light)),SwitchListTile(title:const Text('Light shrine theme'),value:light,onChanged:saving?null:(v)=>settings(motion,v))])),const Padding(padding:EdgeInsets.all(8),child:Text('XP is calculated from stored records, not button presses: 1 per question (max 200/day), 1 per 5 measured focus minutes, 20 per completed slot (max 12/day), 100 per mock (max 2/day). Coins are cosmetic progress points, not currency. Editing or deleting records updates XP, ranks and badges. No penalties for missed days.'))]))]));}
}
class PetalField extends StatefulWidget {const PetalField({super.key});@override State<PetalField> createState()=>_PetalFieldState();}
class _PetalFieldState extends State<PetalField> with SingleTickerProviderStateMixin {late final AnimationController controller=AnimationController(vsync:this,duration:const Duration(seconds:16))..repeat();@override void dispose(){controller.dispose();super.dispose();}@override Widget build(BuildContext context)=>RepaintBoundary(child:CustomPaint(painter:_Petals(controller),size:Size.infinite));}
class _Petals extends CustomPainter {
  final Animation<double> animation;_Petals(this.animation):super(repaint:animation);
  @override void paint(Canvas canvas,Size size){final t=animation.value;final paint=Paint()..color=sakura.withValues(alpha:0.24);for(var i=0;i<14;i++){final y=((t*(1+i%3)+i*0.173)%1)*size.height;final x=(((i*0.618)%1)+0.04*math.sin(t*math.pi*2+i))*size.width;canvas.save();canvas.translate(x,y);canvas.rotate(t*math.pi*2+i);canvas.drawOval(Rect.fromCenter(center:Offset.zero,width:8+i%4,height:4+i%3),paint);canvas.restore();}}
  @override bool shouldRepaint(covariant _Petals oldDelegate)=>false;
}
