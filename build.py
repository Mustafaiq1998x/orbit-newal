"""Build ORBIT locally. Arguments: android.jar, Android SDK build-tools directory, new output folder."""
from pathlib import Path
import subprocess as sp,sys,os,zipfile,tempfile
if len(sys.argv)!=4:sys.exit(__doc__)
jar,sdk,out=[Path(x).resolve() for x in sys.argv[1:]]
app=Path(__file__).resolve().parent/'app'
out.mkdir(parents=True,exist_ok=False)
def run(*args):sp.run([str(v) for v in args],check=True)
def tool(name):return sdk/(name+('.exe' if os.name=='nt' else ''))
with tempfile.TemporaryDirectory(dir=out) as tmp:
 t=Path(tmp)
 classes=t/'classes'
 classes.mkdir()
 run('javac','-proc:none','--release','8','-encoding','UTF-8','-classpath',jar,'-d',classes,*sorted(app.glob('*.java')))
 run('java','-cp',sdk/'lib/d8.jar','com.android.tools.r8.D8','--min-api','34','--lib',jar,'--output',t,*sorted(classes.rglob('*.class')))
 run(tool('aapt2'),'link','-o',t/'base.apk','-I',jar,'--manifest',app/'AndroidManifest.xml','-A',app/'assets')
 with zipfile.ZipFile(t/'base.apk','a',zipfile.ZIP_DEFLATED) as z:z.write(t/'classes.dex','classes.dex')
 run(tool('zipalign'),'-f','4',t/'base.apk',out/'unsigned.apk')
print(out/'unsigned.apk')
