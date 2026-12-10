/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.electrical;
import java.nio.file.*;
import java.util.*;
/** Standalone vector chart export; all values are supplied by recorded result rows. */
public final class SvgBarChart {
 private SvgBarChart(){}
 private static String esc(String s){return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replace("'","&apos;");}
 private static String f(double d){return String.format(Locale.ROOT,"%.4f",d);}
 public static void save(Path file,String title,List<String> labels,List<Double> values)throws java.io.IOException{
  if(labels.isEmpty()||labels.size()!=values.size()||labels.size()>101||values.stream().anyMatch(v->!Double.isFinite(v)||v<0))throw new IllegalArgumentException("No finite nonnegative chart values");
  double max=values.stream().mapToDouble(Double::doubleValue).max().orElseThrow();if(max==0)max=1;max*=1.15;int width=Math.max(840,labels.size()*110+120),height=440;double left=95,top=55,bottom=340,span=width-left-35,step=span/labels.size();var out=new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");out.append("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 ").append(width).append(' ').append(height).append("\" width=\"").append(width).append("\" height=\"440\"><title>").append(esc(title)).append("</title><rect width=\"100%\" height=\"100%\" fill=\"white\"/><g font-family=\"sans-serif\" fill=\"#172b40\" font-size=\"14\">\n");out.append("<text x=\"").append(width/2).append("\" y=\"30\" font-size=\"19\" font-weight=\"bold\" text-anchor=\"middle\">").append(esc(title)).append("</text>\n");
  for(int i=0;i<=5;i++){double y=bottom-(bottom-top)*i/5.;out.append("<path d=\"M").append(left).append(' ').append(y).append(" H").append(width-35).append("\" stroke=\"#dce3e9\"/><text x=\"85\" y=\"").append(y+5).append("\" text-anchor=\"end\">").append(f(max*i/5.)).append("</text>\n");}
  for(int i=0;i<labels.size();i++){double x=left+(i+.5)*step,h=(bottom-top)*values.get(i)/max;out.append("<rect x=\"").append(x-step*.31).append("\" y=\"").append(bottom-h).append("\" width=\"").append(step*.62).append("\" height=\"").append(h).append("\" fill=\"#35668a\"/><text x=\"").append(x).append("\" y=\"").append(bottom-h-7).append("\" text-anchor=\"middle\">").append(f(values.get(i))).append("</text><text x=\"").append(x).append("\" y=\"364\" text-anchor=\"middle\" font-size=\"12\">").append(esc(labels.get(i))).append("</text>\n");}
  out.append("<path d=\"M95 55 V340 H").append(width-35).append("\" fill=\"none\" stroke=\"#172b40\"/><text x=\"").append(width/2).append("\" y=\"415\" text-anchor=\"middle\" font-size=\"12\">JyaPRaS-Sim | simulated operating points</text></g></svg>\n");Files.writeString(file,out.toString(),StandardOpenOption.CREATE_NEW);
 }
}
