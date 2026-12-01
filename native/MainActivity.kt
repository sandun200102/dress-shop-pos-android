package lk.aurevix.aurevix_pos
import android.Manifest
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.util.Base64
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothSocket
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel
import java.util.UUID
import java.net.Socket
import java.net.InetSocketAddress
import android.hardware.usb.UsbManager
import android.hardware.usb.UsbConstants
import android.app.PendingIntent
import java.io.ByteArrayOutputStream

class MainActivity: FlutterActivity() {
 private val uuid=UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
 private lateinit var channel:MethodChannel
 @Volatile private var selected=""
 @Volatile private var socket:BluetoothSocket?=null
 private var fileResult:MethodChannel.Result?=null
 private var exportData=""
 private fun connect(address:String):BluetoothSocket=BluetoothAdapter.getDefaultAdapter().getRemoteDevice(address).createRfcommSocketToServiceRecord(uuid).apply { connect() }
 private fun usbManager()=getSystemService(USB_SERVICE) as UsbManager
 private fun send(address:String,bytes:ByteArray){
 if(address.startsWith("tcp:")){val parts=address.removePrefix("tcp:").split(":");require(parts.size==2);Socket().use{s->s.connect(InetSocketAddress(parts[0],parts[1].toInt()),5000);s.getOutputStream().write(bytes);s.getOutputStream().flush()};return}
 if(address.startsWith("usb:")){val manager=usbManager();val device=manager.deviceList[address.removePrefix("usb:")]?:error("USB printer disconnected");require(manager.hasPermission(device)){"Grant USB permission first"};val connection=manager.openDevice(device)?:error("Cannot open USB device");try{for(i in 0 until device.interfaceCount){val iface=device.getInterface(i);if(iface.interfaceClass!=UsbConstants.USB_CLASS_PRINTER)continue;for(j in 0 until iface.endpointCount){val ep=iface.getEndpoint(j);if(ep.direction!=UsbConstants.USB_DIR_OUT||ep.type!=UsbConstants.USB_ENDPOINT_XFER_BULK)continue;require(connection.claimInterface(iface,true));try{var offset=0;while(offset<bytes.size){val n=connection.bulkTransfer(ep,bytes,offset,minOf(4096,bytes.size-offset),5000);require(n>0){"USB write failed"};offset+=n};return}finally{connection.releaseInterface(iface)}}};error("No USB printer bulk endpoint")}finally{connection.close()}}
 connect(address).use{it.outputStream.write(bytes);it.outputStream.flush()}
 }
 private fun rasterLogo(data:String,width:Int):ByteArray {
 val raw=BitmapFactory.decodeByteArray(Base64.decode(data,Base64.DEFAULT),0,Base64.decode(data,Base64.DEFAULT).size)?:error("Invalid logo")
 val w=minOf(raw.width,width);val h=maxOf(1,raw.height*w/raw.width);val bmp=Bitmap.createScaledBitmap(raw,w,h,true);val stride=(w+7)/8;val bytes=ByteArray(stride*h)
 for(y in 0 until h)for(x in 0 until w){val c=bmp.getPixel(x,y);if(Color.alpha(c)>127 && (Color.red(c)*299+Color.green(c)*587+Color.blue(c)*114)/1000<150){val i=y*stride+x/8;bytes[i]=(bytes[i].toInt() or (128 shr (x%8))).toByte()}}
 val out=ByteArrayOutputStream();out.write(byteArrayOf(29,118,48,0,stride.toByte(),(stride shr 8).toByte(),h.toByte(),(h shr 8).toByte()));out.write(bytes);return out.toByteArray()
 }
 private fun work(result:MethodChannel.Result, action:()->Any?) { Thread { try { val value=action();runOnUiThread {result.success(value)} } catch(e:Exception){runOnUiThread{result.error("DEVICE",e.message,null)}} }.start() }
 override fun configureFlutterEngine(engine:FlutterEngine){super.configureFlutterEngine(engine);channel=MethodChannel(engine.dartExecutor.binaryMessenger,"aurevix/devices");channel.setMethodCallHandler { call,r ->
 try { when(call.method){
 "usbDevices" -> r.success(usbManager().deviceList.values.filter{d->(0 until d.interfaceCount).any{d.getInterface(it).interfaceClass==UsbConstants.USB_CLASS_PRINTER}}.map{mapOf("name" to (it.productName?:it.deviceName),"address" to "usb:${it.deviceName}")})
 "usbPermission" -> {val d=usbManager().deviceList[(call.arguments as String).removePrefix("usb:")]?:error("Device disconnected");if(!usbManager().hasPermission(d)){val intent=Intent("lk.aurevix.USB_PERMISSION").setPackage(packageName);usbManager().requestPermission(d,PendingIntent.getBroadcast(this,0,intent,PendingIntent.FLAG_IMMUTABLE))};r.success(null)}
 "permission" -> {if(Build.VERSION.SDK_INT>=31 && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED)requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT),91);r.success(null)}
 "bluetoothSettings" -> {startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS));r.success(null)}
 "devices" -> {if(Build.VERSION.SDK_INT>=31 && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED){requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT),91);r.success(emptyList<Any>())}else r.success(BluetoothAdapter.getDefaultAdapter()?.bondedDevices?.map {mapOf("name" to (it.name?:"Bluetooth device"),"address" to it.address)}?:emptyList<Map<String, String>>())}
 "scanner" -> {val address=call.arguments as String;selected=address;try{socket?.close()}catch(_:Exception){};Thread {while(selected==address && !isDestroyed){try{val s=connect(address);socket=s;val line=StringBuilder();while(selected==address){val b=s.inputStream.read();if(b<0)break;if(b==10||b==13){if(line.isNotEmpty()){val code=line.toString();line.clear();runOnUiThread{channel.invokeMethod("barcode",code)}}}else if(line.length<512)line.append(b.toChar())};s.close()}catch(_:Exception){};try{Thread.sleep(3000)}catch(_:Exception){break}}}.start();r.success(null)}
 "drawer" -> {val a=call.arguments as String;work(r){send(a,byteArrayOf(27,112,0,25,50));null}}
 "print","label" -> {val a=call.argument<String>("address")!!;val method=call.method;val txt=call.argument<String>("text")?:"";val drawer=call.argument<Boolean>("drawer")?:false;val code=call.argument<String>("code")?:"";val copies=call.argument<Int>("copies")?:1;val logo=call.argument<String>("logo");val shop=call.argument<String>("shop");val width=if(call.argument<String>("width")=="80")576 else 384;val top=(call.argument<Int>("top")?:0).coerceIn(0,20);val bottom=(call.argument<Int>("bottom")?:3).coerceIn(0,20);val height=(call.argument<Int>("height")?:60).coerceIn(20,255);work(r){val out=ByteArrayOutputStream();out.write(byteArrayOf(27,64));repeat(top){out.write(10)};if(method=="label"){require(code.isNotEmpty()&&code.length<=80&&code.all{it.code in 32..126});val bytes=("{B"+code).toByteArray(Charsets.US_ASCII);val labelWidth=((call.argument<Int>("labelWidth")?:48)*8).coerceIn(160,width);val margin=((call.argument<Int>("labelMargin")?:0)*8).coerceIn(0,labelWidth-80);val labelHeight=((call.argument<Int>("labelHeight")?:30)*8).coerceIn(120,800);val module=if((code.length+4)*11*2<=labelWidth-margin)2 else 1;require((code.length+4)*11*module<=labelWidth-margin){"Barcode too wide for label"};val barHeight=minOf(height,(labelHeight-60).coerceAtLeast(20));repeat(copies.coerceIn(1,100)){out.write(byteArrayOf(29,76,margin.toByte(),(margin shr 8).toByte(),29,87,(labelWidth-margin).toByte(),((labelWidth-margin) shr 8).toByte(),27,97,1,29,72,2,29,119,module.toByte(),29,104,barHeight.toByte(),29,107,73,bytes.size.toByte()));out.write(bytes);repeat(maxOf(bottom,(labelHeight-barHeight-30)/24)){out.write(10)}}}else{if(shop!=null){out.write(byteArrayOf(27,97,1));if(!logo.isNullOrEmpty()){out.write(rasterLogo(logo,width));out.write(10)};out.write(byteArrayOf(27,69,1));out.write((shop.uppercase()+"\n").toByteArray(Charsets.US_ASCII));out.write(byteArrayOf(27,69,0,27,97,0))};out.write((txt+"\n").toByteArray(Charsets.US_ASCII));repeat(bottom){out.write(10)};if(drawer)out.write(byteArrayOf(27,112,0,25,50))};send(a,out.toByteArray());null}}
 "export","import" -> {if(fileResult!=null){r.error("BUSY","File chooser active",null)}else{fileResult=r;val exporting=call.method=="export";if(exporting)exportData=call.arguments as String;val intent=Intent(if(exporting)Intent.ACTION_CREATE_DOCUMENT else Intent.ACTION_OPEN_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type="application/json";if(exporting)putExtra(Intent.EXTRA_TITLE,"aurevix-backup.json")};startActivityForResult(intent,if(exporting)101 else 102)}}
 else -> r.notImplemented() }}catch(e:Exception){r.error("DEVICE",e.message,null)}
 }}
 override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){super.onActivityResult(requestCode,resultCode,data);if(requestCode!=101&&requestCode!=102)return;val r=fileResult?:return;fileResult=null;try{val uri=data?.data;if(resultCode!=Activity.RESULT_OK||uri==null){r.success(null);return};if(requestCode==101){contentResolver.openOutputStream(uri)!!.use{it.write(exportData.toByteArray())};exportData="";r.success(null)}else{r.success(contentResolver.openInputStream(uri)!!.bufferedReader().use{it.readText()})}}catch(e:Exception){r.error("FILE",e.message,null)}}
 override fun onDestroy(){selected="";try{socket?.close()}catch(_:Exception){};super.onDestroy()}
}
