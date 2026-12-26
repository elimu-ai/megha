# 1) paints out the astronaut's mouth for the talking frames  2) times each sound so the mouth can follow it
import cv2, numpy as np, subprocess, json
img=cv2.imread('app/src/main/res/drawable-nodpi/astronaut.png',cv2.IMREAD_UNCHANGED); rgb=img[...,:3].copy()
box=np.zeros(rgb.shape[:2],np.uint8); box[205:284,242:320]=1
grey=cv2.cvtColor(rgb,cv2.COLOR_BGR2GRAY)
mask=cv2.dilate(((grey<125)&(box==1)).astype(np.uint8)*255,np.ones((7,7),np.uint8))
out=cv2.inpaint(rgb,mask,6,cv2.INPAINT_TELEA)
# give the patch the same paper grain as the skin around it
noise=np.random.default_rng(3).normal(0,4,grey.shape)[...,None]
out=np.where(mask[...,None]>0,np.clip(out+noise,0,255),out).astype(np.uint8)
cv2.imwrite('app/src/main/res/drawable-nodpi/astronaut_nomouth.png',np.dstack([out,img[...,3]]))

R,HOP=22050,882   # 40 ms frames
def pcm(n):
    b=subprocess.run(['ffmpeg','-loglevel','error','-i',f'app/src/main/assets/audio/{n}.ogg','-f','s16le','-ac','1','-ar',str(R),'-'],capture_output=True,check=True).stdout
    return np.frombuffer(b,np.int16).astype(float)
def loud(x):
    e=np.array([np.sqrt(np.mean(x[i:i+HOP]**2)) for i in range(0,len(x),HOP)])
    return [round(float(v),1) for v in np.clip(e/(np.percentile(e,95)+1e-9),0,1)]
def vowel_start(x, latest=.55):
    """where the spectrum changes most = consonant turns into vowel"""
    H=220; S=np.array([np.log1p(np.abs(np.fft.rfft(x[i:i+512]*np.hanning(512)))) for i in range(0,len(x)-512,H)])
    lo,hi=4,int(len(S)*latest)
    d=[np.linalg.norm(S[i:i+5].mean(0)-S[max(0,i-5):i].mean(0)) for i in range(lo,hi)]
    return round((lo+int(np.argmax(d))+1)*H/R,2)
C=['m','n','s','l','r']; V=['aa','ii','uu','e','o']; T={}
for n in C+V: T[n]=[[0,n]],loud(pcm(n))
for c in C:
    for v in V:
        x=pcm(f'{c}_{v}'); T[f'{c}_{v}']=[[0,c],[vowel_start(x),v]],loud(x)
# English is vowel first, and reuses the closest mouth shape
EC=dict(b='m',p='m',m='m',f='s',v='s',s='s',z='s',d='n',t='n',n='n',g='n',k='n',l='l')
EV=dict(a='aa',e='e',i='ii',o='o',u='aa')
for c,shape in EC.items(): T['eng_'+c]=[[0,shape]],loud(pcm('eng_'+c))
for v,shape in EV.items():
    T['eng_'+v]=[[0,shape]],loud(pcm('eng_'+v))
    for c,end in EC.items():
        x=pcm(f'eng_{v}{c}'); T[f'eng_{v}{c}']=[[0,shape],[vowel_start(x,.85),end]],loud(x)
open('app/src/main/assets/mouth.json','w').write(json.dumps(T,separators=(',',':'))+'\n')
print({k:v[0][1][0] for k,v in T.items() if '_' in k and not k.startswith('eng')})
