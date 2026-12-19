from pathlib import Path
import tempfile, subprocess, re
src=Path('Main.java').read_text()
pattern=r'^ static (?:BigDecimal heldFromDelivered|int receiptDialogWidth|String csvCell)\([^\n]+\{[^\n]*\}'
methods='\n'.join(re.findall(pattern,src,re.M))
assert len(methods.splitlines())==3, 'Missing receipt balance, responsive dialog, or safe CSV implementation'
test=r'''
import java.math.*;
class ReceiptChecks {
METHODS
 public static void main(String[] args) {
  assert heldFromDelivered(new BigDecimal("100.50"),new BigDecimal("70.25")).toPlainString().equals("30.25");
  assert heldFromDelivered(new BigDecimal("100"),BigDecimal.ZERO).intValueExact()==100;
  try{heldFromDelivered(new BigDecimal("100"),new BigDecimal("101"));throw new AssertionError();}catch(IllegalArgumentException expected){}
  try{heldFromDelivered(new BigDecimal("100"),new BigDecimal("-1"));throw new AssertionError();}catch(IllegalArgumentException expected){}
  assert receiptDialogWidth(320)==288;
  assert receiptDialogWidth(880)==700;
  assert csvCell("ب,أ\"").equals("\"ب,أ\"\"\"");
  assert csvCell("  =2+2").startsWith("\"'");
  assert csvCell("\t=2+2").startsWith("\"'");
  System.out.println("8 receipt/CSV assertions passed");
 }
}
'''.replace('METHODS',methods)
with tempfile.TemporaryDirectory() as d:
 p=Path(d,'ReceiptChecks.java')
 p.write_text(test)
 subprocess.run(['java','-ea',str(p)],check=True)
