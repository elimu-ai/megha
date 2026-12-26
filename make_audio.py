import subprocess, os
def say(name, text, speed=120, pitch=62, voice="hi"):
    wav=f"/tmp/{name}.wav"
    subprocess.run(["espeak-ng","-v",voice+"+f3","-s",str(speed),"-p",str(pitch),"-w",wav,text],check=True)
    subprocess.run(["ffmpeg","-y","-loglevel","error","-i",wav,"-af",
      "silenceremove=start_periods=1:start_threshold=-50dB,areverse,silenceremove=start_periods=1:start_threshold=-50dB,areverse,loudnorm=I=-16:TP=-1.5,apad=pad_dur=0.08",
      "-ar","22050","-ac","1","-c:a","libvorbis","-q:a","4",f"app/src/main/assets/audio/{name}.ogg"],check=True)
cons={"m":("म","[[mmmmmmmm]]"),"n":("न","[[nnnnnnnn]]"),"s":("स","[[ssssssss]]"),"l":("ल","[[llllllll]]"),"r":("र","[[rrrrrrrr]]")}
vow={"aa":("आ","ा"),"ii":("ई","ी"),"uu":("ऊ","ू"),"e":("ए","े"),"o":("ओ","ो")}
for k,(c,held) in cons.items():
    say(k,held,100)
    for v,(_,m) in vow.items(): say(k+"_"+v,c+m,95)
for v,(i,_) in vow.items(): say(v,i,90)
# n and l still come out short: slow them down so they can be heard as held sounds
for k,f in (("n","atempo=0.5,atempo=0.6"),("l","atempo=0.55")):
    subprocess.run(["ffmpeg","-y","-loglevel","error","-i",f"/tmp/{k}.wav","-af","silenceremove=start_periods=1:start_threshold=-40dB,areverse,silenceremove=start_periods=1:start_threshold=-40dB,areverse,"+f"{f},loudnorm=I=-16:TP=-1.5,apad=pad_dur=0.08","-ar","22050","-ac","1","-c:a","libvorbis",f"app/src/main/assets/audio/{k}.ogg"],check=True)

# English: two-sound syllables, vowel first. espeak phoneme names are given within [[ ]].
def say_en(name, text, speed):
    say(name, text, speed, voice="en")
en_cons={c:c for c in "bdfgklmnpstvz"}
en_vow={"a":"a","e":"E","i":"I","o":"0","u":"V"}
# Voiced stops are silent on their own, so they get a short neutral vowel
for c,p in en_cons.items(): say_en("eng_"+c,f"[[{p*8 if c in 'flmnsvz' else p+'@' if c in 'bdg' else p}]]",100)
for v,p in en_vow.items():
    say_en("eng_"+v,f"[[{p}]]",90)
    for c,q in en_cons.items(): say_en(f"eng_{v}{c}",f"[['{p}{q}]]",95)
