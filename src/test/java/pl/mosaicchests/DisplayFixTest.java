package pl.mosaicchests;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.bukkit.entity.Display;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Includes the CLIENT renderer's extra Y half-turn, which older model-space-only tests omitted. */
class DisplayFixTest {
 @TempDir Path data;
 LuckyContent.Definition def(String n)throws Exception{Path p=data.resolve("chests.yml");if(!Files.exists(p))try(var in=getClass().getResourceAsStream("/chests.yml")){Files.copy(in,p);}return MosaicChests.load(data).content().definitions().get("mosaicchests:"+n);}
 Vector3f render(Transformation t,Vector3f p){return new Vector3f(-p.x,p.y,-p.z).rotate(t.getRightRotation()).mul(t.getScale()).rotate(t.getLeftRotation()).add(t.getTranslation());}
 void near(Vector3f a,Vector3f b){assertEquals(a.x,b.x,1e-5);assertEquals(a.y,b.y,1e-5);assertEquals(a.z,b.z,1e-5);}
 Transformation pose(float x){return new Transformation(new Vector3f(x,0,0),new Quaternionf(),new Vector3f(1),ItemDisplayPose.compensation());}
 @Test void compensationCancelsVanillaHalfTurn(){var t=pose(0);for(var p:List.of(new Vector3f(1,0,0),new Vector3f(0,1,0),new Vector3f(0,0,1),new Vector3f(.2f,.3f,-.4f)))near(p,render(t,p));}
 @Test void formerIdentityRightRotationReproducesBackwardsFront(){var t=new Transformation(new Vector3f(),new Quaternionf(),new Vector3f(1),new Quaternionf());assertTrue(render(t,new Vector3f(0,0,-1)).z>0);assertTrue(render(pose(0),new Vector3f(0,0,-1)).z<0);}
 @Test void chestFrontFacesPlacerAtEveryCardinalYaw()throws Exception{for(String n:List.of("epicka","legendarna","mityczna"))for(double yaw:List.of(0.,90.,180.,270.,37.)){var t=LuckyTransforms.create(def(n),yaw,0,LuckyMotion.State.closed(yaw));var front=render(t,new Vector3f(0,0,-.4f)).sub(render(t,new Vector3f())).normalize();near(new Vector3f((float)Math.sin(Math.toRadians(yaw)),0,(float)-Math.cos(Math.toRadians(yaw))),front);}}
 @Test void renderedRearHingeStaysFixedDuringOpeningAtAllYaws()throws Exception{var d=def("mityczna");var hinge=new Vector3f(0,(float)d.hingeY(),(float)d.hingeZ());for(double yaw:List.of(0.,45.,90.,180.,270.)){var expected=render(LuckyTransforms.create(d,yaw,0,LuckyMotion.State.closed(yaw)),hinge);for(int i=0;i<=20;i++)near(expected,render(LuckyTransforms.create(d,yaw,1,new LuckyMotion.State(i/20.,yaw,0,true)),hinge));}}
 @Test void renderedFrontLatchRisesAndMovesTowardRearNotThroughBody()throws Exception{var d=def("legendarna");var latch=new Vector3f(0,.18f,-.4f);var closed=render(LuckyTransforms.create(d,0,1,LuckyMotion.State.closed(0)),latch);var opened=render(LuckyTransforms.create(d,0,1,new LuckyMotion.State(1,0,0,true)),latch);assertTrue(opened.y>closed.y+.8);assertTrue(opened.z>closed.z);}
 @Test void skullFrontMatchesChestFrontForAllOrientations()throws Exception{var d=def("mityczna");for(double yaw:List.of(0.,90.,180.,270.,33.)){var chest=LuckyTransforms.create(d,yaw,0,LuckyMotion.State.closed(yaw));var skull=ItemDisplayPose.local(d.scale(),new Vector3f(0,1.2f,0),new Vector3f(.78f),new Quaternionf(),yaw);var chestFront=render(chest,new Vector3f(0,0,-1)).sub(render(chest,new Vector3f())).normalize();var skullFront=render(skull,new Vector3f(0,0,-1)).sub(render(skull,new Vector3f())).normalize();near(chestFront,skullFront);}}
 @Test void skullGentleSwayNeverTurnsItAwayFromLatch()throws Exception{var d=def("mityczna");for(int time=0;time<400;time+=3){var f=InfernoMotion.sample(1,time);var skull=ItemDisplayPose.local(d.scale(),new Vector3f(),new Vector3f(.78f),new Quaternionf().rotationYXZ((float)Math.toRadians(f.skullYaw()),(float)Math.toRadians(f.skullPitch()),0),0);var front=render(skull,new Vector3f(0,0,-1)).sub(render(skull,new Vector3f())).normalize();assertTrue(front.dot(new Vector3f(0,0,-1))>.97);}}
 @Test void effectOffsetsRotateWithChestButNotWithSkullFacing(){var t=ItemDisplayPose.local(1.5,new Vector3f(.2f,1,.3f),new Vector3f(.5f),new Quaternionf().rotationY(1),90);near(new Vector3f(.2f,1,.3f).rotateY((float)-Math.PI/2).mul(1.5f),t.getTranslation());}
 @Test void nonUniformFlameScaleHasCorrectClientTransformOrder(){var t=ItemDisplayPose.local(1.5,new Vector3f(),new Vector3f(.4f,1.2f,.4f),new Quaternionf(),0);near(new Vector3f(.3f,.9f,-.3f),render(t,new Vector3f(.5f,.5f,-.5f)));}
 @Test void effectFactoryDoesNotMutateInputVectorsOrRotation(){var offset=new Vector3f(1,2,3);var size=new Vector3f(2,3,4);var q=new Quaternionf().rotationX(.4f);var before=new Quaternionf(q);ItemDisplayPose.local(1.5,offset,size,q,73);near(new Vector3f(1,2,3),offset);near(new Vector3f(2,3,4),size);assertEquals(before,q);}
 @Test void unchangedOpenLidSendsNoInterpolationRestarts()throws Exception{var d=def("epicka");var target=LuckyTransforms.create(d,35,1,new LuckyMotion.State(1,35,0,true));Display display=mock(Display.class);when(display.getTransformation()).thenReturn(target);for(int tick=0;tick<60;tick+=2)assertFalse(DisplayUpdates.apply(display,LuckyTransforms.create(d,35,1,new LuckyMotion.State(1,35,tick/100.,true)),2));verify(display,never()).setInterpolationDelay(anyInt());verify(display,never()).setInterpolationDuration(anyInt());verify(display,never()).setTransformation(any());}
 @Test void changedPoseUpdatesExactlyOnceAndUsesEngineInterval(){Display display=mock(Display.class);when(display.getTransformation()).thenReturn(pose(0));when(display.getInterpolationDuration()).thenReturn(0);assertTrue(DisplayUpdates.apply(display,pose(.1f),5));verify(display).setInterpolationDuration(5);verify(display).setInterpolationDelay(0);verify(display).setTransformation(any());}
 @Test void existingDurationIsNotResentForMovingDisplay(){Display display=mock(Display.class);when(display.getTransformation()).thenReturn(pose(0));when(display.getInterpolationDuration()).thenReturn(2);assertTrue(DisplayUpdates.apply(display,pose(.1f),2));verify(display,never()).setInterpolationDuration(anyInt());verify(display).setTransformation(any());}
 @Test void quaternionSignChangeIsNotAVisualMovement(){var a=pose(0);var b=new Transformation(new Vector3f(),new Quaternionf(0,0,0,-1),new Vector3f(1),new Quaternionf(0,-1,0,0));assertTrue(DisplayUpdates.same(a,b));}
 @Test void signedZeroAndSubMicronNoiseDoNotRestartInterpolation(){assertTrue(DisplayUpdates.same(pose(0),pose(-0.0f)));assertTrue(DisplayUpdates.same(pose(0),pose(.0000002f)));assertFalse(DisplayUpdates.same(pose(0),pose(.0001f)));}
 @Test void realRotationAndScaleChangesAreNotSuppressed(){var a=pose(0);var rotated=new Transformation(new Vector3f(),new Quaternionf().rotationX(.01f),new Vector3f(1),ItemDisplayPose.compensation());var scaled=new Transformation(new Vector3f(),new Quaternionf(),new Vector3f(1.01f),ItemDisplayPose.compensation());assertFalse(DisplayUpdates.same(a,rotated));assertFalse(DisplayUpdates.same(a,scaled));}
 @Test void durationLimitsAreValidatedBeforeTouchingEntity(){Display display=mock(Display.class);assertThrows(Exception.class,()->DisplayUpdates.apply(display,pose(0),0));assertThrows(Exception.class,()->DisplayUpdates.apply(display,pose(0),21));verifyNoInteractions(display);}
 @Test void oldDirectRepeatSettersAreAbsentFromFrameLoops()throws Exception{for(String n:List.of("LuckyDecorations","ChestVisuals")){String s=Files.readString(Path.of("src/main/java/pl/mosaicchests/"+n+".java"));assertTrue(s.contains("DisplayUpdates.apply("));assertFalse(s.contains("display.setInterpolationDelay(0)"));assertFalse(s.contains("effects.forEach(e->e.setInterpolationDuration"));}}
}
