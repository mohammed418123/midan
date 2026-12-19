package ye.field.midan;
import android.content.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.database.*;
import java.io.*;
public class UpdateFile extends ContentProvider{
 static final Uri URI=Uri.parse("content://ye.field.midan.update/Midan.apk");
 File apk(){return new File(getContext().getCacheDir(),"Midan.apk");}
 public boolean onCreate(){return true;}
 public String getType(Uri u){return "application/vnd.android.package-archive";}
 public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{if(!URI.equals(u)||!"r".equals(mode))throw new FileNotFoundException();return ParcelFileDescriptor.open(apk(),ParcelFileDescriptor.MODE_READ_ONLY);}
 public Cursor query(Uri u,String[] p,String w,String[] a,String s){if(!URI.equals(u))return null;MatrixCursor c=new MatrixCursor(new String[]{"_display_name","_size"});c.addRow(new Object[]{"Midan.apk",apk().length()});return c;}
 public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
 public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
 public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
}
