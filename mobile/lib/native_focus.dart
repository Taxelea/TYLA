import 'package:flutter/services.dart';
import 'api.dart';
import 'domain.dart';
class NativeFocus {
  static const channel=MethodChannel('com.taxelea/focus');
  Future<Json> state() async => object(await channel.invokeMethod('state'));
  Future<void> bind(String userId) => channel.invokeMethod<void>('bind',{'userId':userId});
  Future<void> openWorkspace() => channel.invokeMethod<void>('openWorkspace');
  Future<void> unbind() => channel.invokeMethod<void>('unbind');
  Future<List<Json>> records() async => objects(await channel.invokeMethod('records'));
  Future<void> markUploaded(String id)=>channel.invokeMethod<void>('markUploaded',{'id':id});
  Future<int> sync(Api api) async {
    var n=0;
    for(final r in await records()) {
      await api.call('POST','/focus/sessions',body:sessionPayload(r));
      await markUploaded(r['id'] as String); n++;
    }
    return n;
  }
}
