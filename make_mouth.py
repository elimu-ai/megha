# Paints out the astronaut's mouth for the talking frames
import cv2, numpy as np
img=cv2.imread('app/src/main/res/drawable-nodpi/astronaut.png',cv2.IMREAD_UNCHANGED); rgb=img[...,:3].copy()
box=np.zeros(rgb.shape[:2],np.uint8); box[205:284,242:320]=1
grey=cv2.cvtColor(rgb,cv2.COLOR_BGR2GRAY)
mask=cv2.dilate(((grey<125)&(box==1)).astype(np.uint8)*255,np.ones((7,7),np.uint8))
out=cv2.inpaint(rgb,mask,6,cv2.INPAINT_TELEA)
# give the patch the same paper grain as the skin around it
noise=np.random.default_rng(3).normal(0,4,grey.shape)[...,None]
out=np.where(mask[...,None]>0,np.clip(out+noise,0,255),out).astype(np.uint8)
cv2.imwrite('app/src/main/res/drawable-nodpi/astronaut_nomouth.png',np.dstack([out,img[...,3]]))
