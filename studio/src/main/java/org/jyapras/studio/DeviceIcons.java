/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.studio;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.shape.*;
import javafx.scene.layout.Pane;
import org.jyapras.sim.infrastructure.Infrastructure.Kind;
/** Original vector line artwork. No fonts or external icon dependencies. */
final class DeviceIcons {
 private DeviceIcons(){}
 private static SVGPath path(String data,String color){var p=new SVGPath();p.setContent(data);p.setFill(Color.TRANSPARENT);p.setStroke(Color.web(color));p.setStrokeWidth(1.8);p.setStrokeLineCap(StrokeLineCap.ROUND);p.setStrokeLineJoin(StrokeLineJoin.ROUND);return p;}
 private static Pane art(String data,String color,double size){var g=new Group(path(data,color));g.getTransforms().add(new javafx.scene.transform.Scale(size/32,size/32,0,0));var pane=new Pane(g);pane.setMinSize(size,size);pane.setPrefSize(size,size);pane.setMaxSize(size,size);pane.setMouseTransparent(true);return pane;}
 static Pane device(String id,Kind kind,double size){String n=id.toLowerCase(java.util.Locale.ROOT);String d;
 if(n.startsWith("solar"))d="M5 9 H25 L29 23 H2 Z M4 16 H27 M11 9 L10 23 M19 9 L20 23 M12 23 V29 H22 M16 3 V6 M5 4 L8 7";
 else if(n.startsWith("grid"))d="M16 2 L5 29 M16 2 L27 29 M8 20 H24 M11 12 H21 M5 9 H27 M3 16 H29 M8 20 L27 29 M24 20 L5 29";
 else if(n.startsWith("generator"))d="M4 7 H28 V25 H4 Z M8 12 H24 M8 20 H12 M18 20 H24 M8 25 V28 M24 25 V28";
 else if(n.startsWith("switch"))d="M3 5 H29 V27 H3 Z M7 12 H13 M19 12 H25 M13 12 L19 8 M7 21 H25";
 else if(n.startsWith("ero")||n.startsWith("outlet"))d="M7 2 H25 V30 H7 Z M10 5 H22 V11 H10 Z M12 17 V24 M20 17 V24";
 else if(kind==Kind.ROUTER)d="M3 7 H29 V25 H3 Z M7 12 H25 M21 9 L25 12 L21 15 M25 19 H7 M11 16 L7 19 L11 22";
 else if(n.startsWith("lighting"))d="M10 21 C10 17 6 16 6 11 A10 10 0 0 1 26 11 C26 16 22 17 22 21 Z M11 25 H21 M13 29 H19";
 else if(n.startsWith("refrigerator"))d="M8 3 H24 V29 H8 Z M8 13 H24 M12 7 V10 M12 17 V22";
 else if(n.startsWith("computer"))d="M3 4 H29 V22 H3 Z M16 22 V28 M9 28 H23";
 else if(n.startsWith("hvac"))d="M3 6 H29 V19 H3 Z M6 15 H26 M8 22 L6 27 M16 22 V28 M24 22 L26 27";
 else if(n.startsWith("washer"))d="M5 3 H27 V29 H5 Z M5 9 H27 M10 6 H12 M16 19 m-7 0 a7 7 0 1 0 14 0 a7 7 0 1 0 -14 0";
 else if(n.startsWith("ev"))d="M6 3 H21 V29 H6 Z M9 6 H18 V13 H9 Z M21 9 Q30 9 28 21 H24 M14 16 L10 22 H15 L12 27";
 else if(n.startsWith("server"))d="M6 3 H26 V29 H6 Z M6 12 H26 M6 21 H26 M10 7 H12 M10 16 H12 M10 25 H12";
 else if(n.startsWith("laboratory"))d="M12 3 H20 M14 3 V13 L5 27 H27 L18 13 V3 M9 21 H23";
 else if(n.startsWith("lecture")||n.startsWith("office"))d="M4 29 V10 L16 3 L28 10 V29 Z M9 13 H13 V17 H9 Z M19 13 H23 V17 H19 Z M13 29 V22 H19 V29";
 else if(n.startsWith("motor"))d="M5 8 H25 V24 H5 Z M9 8 V24 M14 8 V24 M19 8 V24 M25 16 H30 M8 24 V28 H23";
 else if(n.startsWith("fan"))d="M16 16 m-13 0 a13 13 0 1 0 26 0 a13 13 0 1 0 -26 0 M16 16 Q6 4 17 6 Q22 9 16 16 Q30 15 25 24 Q20 28 16 16 Q6 28 5 19 Q6 14 16 16";
 else if(n.startsWith("machine"))d="M3 28 V13 H11 V5 H20 V13 H29 V28 Z M7 18 H13 V23 H7 Z M19 18 H25 V23 H19 Z";
 else d=kind==Kind.SOURCE?"M18 2 L6 18 H15 L12 30 L26 13 H17 Z":"M5 13 L16 4 L27 13 V28 H5 Z M13 28 V20 H19 V28";
 return art(d,kind==Kind.SOURCE?"#a66b16":kind==Kind.ROUTER?"#2563eb":"#475569",size);}
 static Node tool(String name){String d=switch(name){case "New","New infrastructure"->"M7 3 H21 L27 9 V29 H7 Z M21 3 V9 H27 M12 17 H22 M17 12 V22";case "Open"->"M3 8 H13 L16 11 H29 L25 27 H3 Z";case "Save"->"M4 3 H25 L29 7 V29 H4 Z M10 3 V13 H23 V3 M9 29 V19 H24 V29";case "Select","Select / move"->"M6 3 L25 18 H17 L13 28 Z";case "Connect","Connect ports"->"M3 11 H12 V21 H3 Z M20 11 H29 V21 H20 Z M12 16 H20";case "Delete","Delete selection"->"M5 8 H27 M9 8 L11 29 H21 L23 8 M12 8 V3 H20 V8";case "Analyze","Analyze request","Analyze routes","Analyze delivery","Compare models"->"M14 14 m-9 0 a9 9 0 1 0 18 0 a9 9 0 1 0 -18 0 M21 21 L29 29";case "Validate","Validate topology"->"M3 16 L12 25 L29 6";case "Start power preview"->"M8 4 L27 16 L8 28 Z";case "Pause"->"M10 5 V27 M22 5 V27";case "Step","Step slot"->"M5 5 L22 16 L5 27 Z M27 5 V27";case "Reset","Reset preview"->"M5 5 V15 H15 M5 15 A12 12 0 1 1 7 25";case "Zoom +","Zoom in"->"M14 14 m-9 0 a9 9 0 1 0 18 0 a9 9 0 1 0 -18 0 M21 21 L29 29 M9 14 H19 M14 9 V19";case "Zoom -","Zoom out"->"M14 14 m-9 0 a9 9 0 1 0 18 0 a9 9 0 1 0 -18 0 M21 21 L29 29 M9 14 H19";case "Greedy"->"M4 8 H18 L27 16 L18 24 H4 M18 8 V24";case "MILP"->"M5 3 H27 V29 H5 Z M9 7 H23 V12 H9 Z M9 17 H12 M20 17 H23 M9 23 H12 M20 23 H23";case "GP"->"M4 27 V5 M4 27 H29 M7 8 Q12 23 27 24";case "Hybrid","Concurrent delivery","Graph reservation trial","Generate graph","Generate conservative graph","Alternative routing"->"M16 5 V12 M6 23 V16 H26 V23 M16 12 V16 M12 3 H20 V9 H12 Z M2 23 H10 V29 H2 Z M22 23 H30 V29 H22 Z";case "Compare"->"M4 28 V16 H10 V28 Z M13 28 V6 H19 V28 Z M22 28 V11 H28 V28 Z";case "Randomized"->"M4 7 H10 L23 25 H29 M4 25 H10 L23 7 H29 M25 3 L29 7 L25 11 M25 21 L29 25 L25 29";case "Advanced","Sensitivity","Sensitivity Analysis","Optimization tools"->"M4 7 H28 M4 16 H28 M4 25 H28 M10 3 V11 M22 12 V20 M14 21 V29";case "Research tools","Batch campaign","Ablation","Ablation Analysis"->"M12 3 H20 M14 3 V12 L5 27 H27 L18 12 V3 M10 21 H22";case "Export CSV","Export analysis","Export cable readings CSV"->"M4 4 H28 V28 H4 Z M4 12 H28 M4 20 H28 M12 4 V28 M20 4 V28";case "Appliance control","Electrical tools"->"M12 3 V11 M20 3 V11 M8 11 H24 V16 Q24 23 16 23 V29 Q8 23 8 16 Z";case "Stop / reset","Stop Power System"->"M7 7 H25 V25 H7 Z";case "Start Power System","Simulation tools"->"M8 4 L27 16 L8 28 Z";case "Edit cable","Apply device settings","Configure selected device","Design tools"->"M5 23 L22 6 L26 10 L9 27 H5 Z M19 9 L23 13";case "Analysis tools"->"M3 28 V4 M3 28 H29 M7 23 L13 15 L19 19 L28 6";case "Smart Home ERO","Residential"->"M3 14 L16 3 L29 14 M6 12 V29 H26 V12 M13 29 V20 H19 V29";default->null;};return d==null?null:art(d,"#35668a",18);}
}
