package ye.field.midan;
import android.content.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.database.*;
import java.io.*;
public class UpdateFile extends ContentProvider{
 static final Uri URI=Uri.parse("content://ye.field.midan.update/Midan.apk");
 static final Uri CAMERA=Uri.parse("content://ye.field.midan.update/camera.jpg"); // مخرج كاميرا الهاتف لصور الإخلاء
 File apk(){return new File(getContext().getCacheDir(),"Midan.apk");}
 File shot(){return new File(getContext().getCacheDir(),"camera.jpg");}
 public boolean onCreate(){return true;}
 public String getType(Uri u){return CAMERA.equals(u)?"image/jpeg":"application/vnd.android.package-archive";}
 public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{
  if(CAMERA.equals(u))return ParcelFileDescriptor.open(shot(),ParcelFileDescriptor.parseMode(mode)|(mode.contains("w")?ParcelFileDescriptor.MODE_CREATE:0));
  if(!URI.equals(u)||!"r".equals(mode))throw new FileNotFoundException();return ParcelFileDescriptor.open(apk(),ParcelFileDescriptor.MODE_READ_ONLY);}
 public Cursor query(Uri u,String[] p,String w,String[] a,String s){File f=CAMERA.equals(u)?shot():URI.equals(u)?apk():null;if(f==null)return null;MatrixCursor c=new MatrixCursor(new String[]{"_display_name","_size"});c.addRow(new Object[]{f.getName(),f.length()});return c;}
 public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
 public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
 public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
}
