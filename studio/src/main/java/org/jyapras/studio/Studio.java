package org.jyapras.studio;

import javafx.application.Application;
import javafx.animation.*;
import javafx.util.Duration;
import java.nio.file.Files;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.*;
import javafx.stage.*;
import org.jyapras.sim.topology.*;
import org.jyapras.sim.model.EnergyRequest;
import static org.jyapras.sim.infrastructure.Infrastructure.*;
import java.util.*;
import java.nio.file.Path;

/** Desktop view; no duplicated electrical equations. */
public final class Studio extends Application {
    private Design design=Design.empty();
    private boolean physical=false;
    private final TabPane workspaces=new TabPane();
    private final BorderPane root=new BorderPane();
    private final BorderPane physicalHost=new BorderPane(), graphHost=new BorderPane();
    private Tab physicalTab,graphTab,cableTab;
    private ElectricalStudio electrical;
    private Design syncedDesign;
    private long syncedRevision;
    private boolean tabGuard;
    private final Map<String,Group> linkVisuals=new HashMap<>();
    private boolean liveCables=true, snapGrid=false;
    private final Label plane=new Label("  ABSTRACT GRAPH | Fixed-efficiency energy service model");
    private final Label modeLabel=new Label("Abstract Graph");
    private void setMode(boolean value){physical=value;modeLabel.setText(value?"Physical Infrastructure (preview)":"Abstract Graph");plane.setText(value?"  PHYSICAL INFRASTRUCTURE PREVIEW | Abstract service links; no cable solver":"  ABSTRACT GRAPH | Fixed-efficiency energy service model");renderGraph();message("View changed; same abstract model and results. Use Cable-Aware tab for electrical execution.");}
    private DeviceCatalog.Template template;
    private final Label meter=new Label("Supply: 0 W | Consumption: 0 W | Loss: 0 W");
    private final javafx.scene.chart.LineChart<Number,Number> monitor=makeMonitor();
    private final javafx.scene.chart.XYChart.Series<Number,Number> supplySeries=new javafx.scene.chart.XYChart.Series<>(), demandSeries=new javafx.scene.chart.XYChart.Series<>(), lossSeries=new javafx.scene.chart.XYChart.Series<>();
    private final Pane canvas=new Pane();
    private ScrollPane canvasScroll;
    private final VBox inspector=new VBox(8);
    private final TextArea log=new TextArea();
    private final Label status=new Label();
    private final ComboBox<String> source=new ComboBox<>(),load=new ComboBox<>();
    private final TextField energy=new TextField("10"),power=new TextField("10"),slots=new TextField("2"),hours=new TextField("0.5"),k=new TextField("2");
    private final Map<String,Group> visuals=new HashMap<>();
    private final Set<String> selectedPath=new HashSet<>(), rejectedPath=new HashSet<>();
    private final Map<String,DeliveryPreview.Flow> flow=new HashMap<>();
    private final Label dashboard=new Label("No analysis yet"), guide=new Label("1. Choose source and load.  2. Set requested Wh.  3. Analyze.  4. Step or Play.");
    private DeliveryPreview.Result preview;
    private int cursor;
    private Timeline timer;
    private boolean playback;
    private double shownSource,shownDelivered;
    private void invalidateRequest(){if(preview!=null){resetPreview();log.clear();renderGraph();message("Request changed; analyze again.");}}
    private void resetPreview(){if(timer!=null)timer.stop();playback=false;preview=null;cursor=0;shownSource=shownDelivered=0;flow.clear();selectedPath.clear();rejectedPath.clear();dashboard.setText("No analysis yet");meter.setText("Supply: 0 W | Consumption: 0 W | Loss: 0 W");supplySeries.getData().clear();demandSeries.getData().clear();lossSeries.getData().clear();}
    private void step(){if(preview==null||preview.chosen().isEmpty()){message("Analyze a feasible request first.");return;}if(cursor>=preview.slots().size()){if(timer!=null)timer.stop();message("Preview complete. Analyze again to reset.");return;}var slot=preview.slots().get(cursor++);flow.clear();for(var f:slot.flows())flow.put(f.link(),f);shownSource+=slot.sourceWh();shownDelivered+=slot.deliveredWh();double inputW=slot.flows().isEmpty()?0:slot.flows().getFirst().inputW();double outputW=slot.destinationW();meter.setText(String.format(Locale.ROOT,"Supply %.3f W | Consumption %.3f W | Loss %.3f W",inputW,outputW,inputW-outputW));supplySeries.getData().add(new javafx.scene.chart.XYChart.Data<>(cursor,inputW));demandSeries.getData().add(new javafx.scene.chart.XYChart.Data<>(cursor,outputW));lossSeries.getData().add(new javafx.scene.chart.XYChart.Data<>(cursor,inputW-outputW));dashboard.setText(String.format(Locale.ROOT,"MODELED slot %d/%d | Source %.3f Wh | Delivered %.3f Wh | Loss %.3f Wh",cursor,preview.slots().size(),shownSource,shownDelivered,shownSource-shownDelivered));log.appendText(String.format(Locale.ROOT,"SLOT %d: destination %.3f W; delivered %.3f Wh%n",slot.index(),slot.destinationW(),slot.deliveredWh()));renderGraph();if(cursor==preview.slots().size()){if(timer!=null)timer.stop();playback=false;message("Modeled preview complete; no resources reserved.");}}
    private void play(){if(preview==null||preview.chosen().isEmpty()||cursor>=preview.slots().size()){message("Analyze first, or analyze again to reset.");return;}if(timer!=null)timer.stop();timer=new Timeline(new KeyFrame(Duration.seconds(1),e->step()));timer.setCycleCount(Animation.INDEFINITE);playback=true;timer.play();}
    private void pause(){if(timer!=null)timer.stop();playback=false;message("Preview paused.");}
    private void exportReport(){if(preview==null)throw new IllegalStateException("Analyze first");var fc=new FileChooser();fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text report","*.txt"));var f=fc.showSaveDialog(stage);if(f!=null)try{Files.writeString(f.toPath(),"JyaPRaS single-request modeled preview; no reservations\n"+dashboard.getText()+"\n"+log.getText());}catch(Exception ex){error(ex);}}

    private String selectedDevice,selectedLink,connectFrom;
    private Kind placement;
    private boolean connecting,dirty;
    private Stage stage;
    private Path file;
    private int seq=1;
    private double zoom=1;
    private final Group canvasGroup=new Group(canvas);
    public static void main(String[] args){launch(args);}
    @Override public void start(Stage window){
        stage=window;stage.setTitle("JyaPRaS Studio v0.1.1 | Synchronized workspaces");
        root.setStyle("-fx-font-family: 'Segoe UI'; -fx-font-size: 13px; -fx-background-color: #eaf0f6;");
        var heading=new Label("JyaPRaS Studio  /  Programmable Energy Infrastructure");heading.setStyle("-fx-font-size: 19px; -fx-font-weight: bold; -fx-text-fill: white;");
        modeLabel.setStyle("-fx-text-fill:white;-fx-font-weight:bold;");var spacer=new Region();HBox.setHgrow(spacer,Priority.ALWAYS);var banner=new HBox(12,heading,spacer,modeLabel);banner.setPadding(new Insets(12));banner.setStyle("-fx-background-color: #17334b;");
        var menus=new MenuBar(menu("File",item("New infrastructure",()->replace(Design.empty())),item("Open",this::open),item("Save",this::save),item("Export analysis",this::exportReport)),menu("Workspace",item("Abstract Graph",()->workspaces.getSelectionModel().select(graphTab)),item("Physical Infrastructure",()->workspaces.getSelectionModel().select(physicalTab)),item("Cable-aware Infrastructure (electrical)",()->workspaces.getSelectionModel().select(cableTab))),menu("Design",item("Select / move",this::selectMode),item("Connect",this::connectMode),item("Delete selection",this::delete),item("Configure selected device",()->{if(selectedDevice!=null)configure(selectedDevice);})),menu("Scenarios",item("Direct delivery",()->loadScenario("direct")),item("Residential",()->loadScenario("home")),item("Campus",()->loadScenario("campus")),item("Industrial",()->loadScenario("industrial")),item("Alternative routing",()->loadScenario("alternative"))),menu("Simulation",item("Validate topology",this::validateDesign),item("Analyze request",this::analyze),item("Start power preview",this::startPower),item("Step slot",this::step),item("Pause",this::pause),item("Reset preview",()->{resetPreview();renderGraph();})),menu("View",item("Toggle live cable dragging",()->{liveCables=!liveCables;message("Live cable dragging: "+liveCables);}),item("Toggle snap to grid",()->{snapGrid=!snapGrid;message("Snap to grid: "+snapGrid);}),item("Zoom in",()->zoom(1.15)),item("Zoom out",()->zoom(1/1.15))),menu("Help",item("Quick start",()->new Alert(Alert.AlertType.INFORMATION,"Choose a device category, select a device, click the canvas. Connect source to router to load. Choose a request and Start power preview. All appliances are static DC service abstractions; only one request runs at a time.").showAndWait())));
        var designTools=new ToolBar(button("New",()->replace(Design.empty())),button("Open",this::open),button("Save",this::save),new Separator(),button("Select",this::selectMode),button("Connect",this::connectMode),button("Delete",this::delete),new Separator(),button("Zoom +",()->zoom(1.15)),button("Zoom -",()->zoom(1/1.15)));
        var simulationTools=new ToolBar(button("Validate",this::validateDesign),button("Analyze",this::analyze),button("Start power preview",this::startPower),button("Step",this::step),button("Pause",this::pause),button("Reset",()->{resetPreview();renderGraph();}));
        var tabs=new TabPane(tab("Design tools",designTools),tab("Simulation tools",simulationTools),tab("Optimization tools",new OptimizationPane(stage)));tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        root.setTop(new VBox(banner,menus,tabs));
        var categories=new Accordion();for(var category:DeviceCatalog.categories()){var list=new TilePane(6,6);list.setPrefColumns(2);list.setPadding(new Insets(5));for(var t:DeviceCatalog.templates())if(t.category().equals(category)){var b=button(t.label(),()->{template=t;place(t.kind());});b.setGraphic(DeviceIcons.device(t.prefix(),t.kind(),38));b.setContentDisplay(ContentDisplay.TOP);b.setWrapText(true);b.setPrefSize(91,82);b.setTooltip(new Tooltip(t.label()+": "+t.description()));list.getChildren().add(b);}categories.getPanes().add(new TitledPane(category,list));}var access=new TilePane(6,6);var outlet=button("ERO (abstract)",()->{place(Kind.ROUTER);template=new DeviceCatalog.Template("Energy access","ERO (abstract)","ERO",Kind.ROUTER,0,0,"ERO","Abstract transit node; use Cable-Aware for switching.");});outlet.setGraphic(DeviceIcons.device("ERO",Kind.ROUTER,38));outlet.setContentDisplay(ContentDisplay.TOP);outlet.setTooltip(new Tooltip("Abstract transit node; no outlet switching here"));access.getChildren().add(outlet);categories.getPanes().add(new TitledPane("Energy access",access));categories.setExpandedPane(categories.getPanes().getFirst());
        var palette=new VBox(8,new Label("DEVICE LIBRARY"),categories,new Label("Choose a device, then click the canvas.\nStatic DC service abstractions."));palette.setPadding(new Insets(10));palette.setPrefWidth(235);var paletteScroll=new ScrollPane(palette);paletteScroll.setFitToWidth(true);paletteScroll.setPrefWidth(250);
        canvas.setPrefSize(900,600);canvas.setMinSize(0,0);canvas.setStyle("-fx-background-color: white;");
        canvas.setOnMouseClicked(e->{if(e.getTarget()==canvas&&placement!=null){try{var kind=placement;var t=template;var id=next(t==null?kind.name().substring(0,1):t.prefix()+"_");var updated=design.add(new Device(id,kind,e.getX(),e.getY()));if(t!=null&&kind==Kind.SOURCE)updated=updated.budget(id,new Design.Budget(t.watts(),t.wh()));change(updated);if(t!=null&&kind==Kind.LOAD){load.setValue(id);power.setText(Double.toString(t.watts()));energy.setText(Double.toString(t.wh()));}selectedDevice=id;selectedLink=null;placement=null;render();}catch(Exception ex){error(ex);}}});
        var scroll=new ScrollPane(canvasGroup);canvasScroll=scroll;scroll.setPannable(true);var center=new VBox(plane,scroll);VBox.setVgrow(scroll,Priority.ALWAYS);
        inspector.setPadding(new Insets(12));inspector.setPrefWidth(255);inspector.setStyle("-fx-background-color: white;");var right=new ScrollPane(inspector);right.setFitToWidth(true);right.setPrefWidth(270);var split=new SplitPane(paletteScroll,center,right);split.setDividerPositions(.19,.78);root.setCenter(split);scroll.viewportBoundsProperty().addListener((o,a,b)->{if(b.getWidth()>0 && b.getHeight()>0)renderGraph();});
        log.setEditable(false);log.setPrefRowCount(6);log.setStyle("-fx-font-family: monospace;");
        dashboard.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #17334b;");supplySeries.setName("Source output W");demandSeries.setName("Delivered W");lossSeries.setName("Loss W");monitor.getData().addAll(supplySeries,demandSeries,lossSeries);var views=new TabPane(tab("Energy monitor",new VBox(4,meter,dashboard,monitor)),tab("Events",log),tab("Guide",new VBox(guide,new Label("Select a source and load, then start a single-request preview. No reservations or physical execution."))));views.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);views.setPrefHeight(220);var bottom=new VBox(5,views,status);bottom.setPadding(new Insets(6));var vertical=new SplitPane(split,bottom);vertical.setOrientation(Orientation.VERTICAL);vertical.setDividerPositions(.73);root.setCenter(vertical);
        physicalTab=tab("Physical Infrastructure",physicalHost);graphTab=tab("Abstract Graph",graphHost);
        electrical=new ElectricalStudio(stage,this::importElectricalGraph,this::open);
        cableTab=tab("Cable-Aware Infrastructure",electrical.view());
        workspaces.getTabs().addAll(physicalTab,graphTab,cableTab);
        workspaces.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        workspaces.getSelectionModel().selectedItemProperty().addListener((o,a,b)->{
            if(tabGuard)return;
            if(b==cableTab){if(playback)pause();try{if(design!=syncedDesign){var alert=new Alert(Alert.AlertType.CONFIRMATION,"Synchronize abstract topology into electrical workspace? Missing parameters use synthetic 48 V, 14 AWG, 5 m presets. Existing matching cables are retained; abstract efficiency and horizon budget are not electrical parameters.",ButtonType.OK,ButtonType.CANCEL);alert.initOwner(stage);if(alert.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK){tabGuard=true;workspaces.getSelectionModel().select(a);tabGuard=false;return;}electrical.syncFrom(design);electrical.syncRequest(source.getValue(),load.getValue(),power.getText(),Double.parseDouble(hours.getText())*Integer.parseInt(slots.getText()));syncedDesign=design;syncedRevision=electrical.revision();}}catch(Exception ex){error(ex);tabGuard=true;workspaces.getSelectionModel().select(a);tabGuard=false;}return;}
            if(a==cableTab&&electrical.revision()!=syncedRevision){try{design=electrical.syncGraph();dirty=true;file=null;clearSelection();refreshChoices();if(source.getItems().contains(electrical.selectedSource()))source.setValue(electrical.selectedSource());if(load.getItems().contains(electrical.selectedLoad()))load.setValue(electrical.selectedLoad());syncedDesign=design;syncedRevision=electrical.revision();}catch(Exception ex){error(ex);tabGuard=true;workspaces.getSelectionModel().select(a);tabGuard=false;return;}}
            physicalHost.setCenter(null);graphHost.setCenter(null);
            (b==physicalTab?physicalHost:graphHost).setCenter(root);
            setMode(b==physicalTab);
        });
        physicalHost.setCenter(root);setMode(true);syncedDesign=design;
        var title=new Label("JyaPRaS Studio | v0.1.1");title.setStyle("-fx-background-color:#17334b;-fx-text-fill:white;-fx-font-weight:bold;-fx-padding:8;");title.setMaxWidth(Double.MAX_VALUE);var globalHelp=new MenuBar(menu("Help",item("About JyaPRaS",this::showDeveloperAbout)));var credit=new Label("Developed by Prof. Dr. Bishnu Prasad Gautam | Suwa University of Science, Nagano, Japan");credit.setStyle("-fx-padding:4 8;-fx-font-size:11px;-fx-text-fill:#17334b;");var shell=new VBox(title,globalHelp,workspaces,credit);VBox.setVgrow(workspaces,Priority.ALWAYS);stage.setScene(new Scene(shell,1350,850));stage.setMinWidth(950);stage.setMinHeight(650);stage.setOnCloseRequest(e->{if(!confirmDiscard()||!electrical.discard())e.consume();});refreshChoices();render();for(var f:List.of(energy,power,slots,hours,k))f.textProperty().addListener((o,a,b)->invalidateRequest());source.valueProperty().addListener((o,a,b)->invalidateRequest());load.valueProperty().addListener((o,a,b)->invalidateRequest());stage.show();message("Ready. Workspace changes synchronize on tab transitions; electrical completion requires confirmation.");
    }
    private void showDeveloperAbout(){
        var a=new Alert(Alert.AlertType.INFORMATION);
        a.initOwner(stage);a.setTitle("About JyaPRaS");a.setHeaderText("JyaPRaS Studio v0.1.1");
        a.setContentText("Programmable Energy Routing and Switching\n\nDeveloped by Prof. Dr. Bishnu Prasad Gautam\nDepartment of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan\n\nJyaguchi Research Ecosystem\nhttps://github.com/jygauchi3535/JyaPRaS-Sim");
        a.showAndWait();
    }
    private void importElectricalGraph(Design d){
        if(!confirmDiscard())return;
        clearSelection();design=d;file=null;dirty=true;refreshChoices();render();syncedDesign=design;syncedRevision=electrical.revision();
        workspaces.getSelectionModel().select(graphTab);
        message("Imported conservative single-request snapshot. Not linked to electrical edits; save as a new graph project.");
    }
    private static javafx.scene.chart.LineChart<Number,Number> makeMonitor(){var x=new javafx.scene.chart.NumberAxis();x.setLabel("Completed slot");var y=new javafx.scene.chart.NumberAxis();y.setLabel("Power (W)");var chart=new javafx.scene.chart.LineChart<Number,Number>(x,y);chart.setAnimated(false);chart.setCreateSymbols(true);chart.setPrefHeight(145);return chart;}
    private Menu menu(String name,MenuItem... items){var m=new Menu(name);m.getItems().addAll(items);return m;}
    private MenuItem item(String name,Runnable action){var m=new MenuItem(name);var graphic=DeviceIcons.tool(name);if(graphic!=null)m.setGraphic(graphic);m.setOnAction(e->{try{action.run();}catch(Exception ex){error(ex);}});return m;}
    private Tab tab(String name,Node node){var t=new Tab(name,node);t.setClosable(false);t.setGraphic(DeviceIcons.tool(name));return t;}
    private void selectMode(){placement=null;template=null;connecting=false;connectFrom=null;message("Select or drag a device.");}
    private void connectMode(){placement=null;template=null;connecting=true;connectFrom=null;message("Select origin then destination; dedicated ports created automatically.");}
    private void validateDesign(){message("Valid infrastructure snapshot: "+design.graph().devices().size()+" devices; "+design.graph().ports().size()+" ports.");}
    private void startPower(){analyze();if(preview!=null&&preview.chosen().isPresent())play();}
    private void loadScenario(String key){if(!confirmDiscard())return;var sc=DeviceCatalog.scenario(key);design=sc.design();file=null;dirty=false;clearSelection();refreshChoices();source.setValue(sc.source());load.setValue(sc.load());energy.setText(Double.toString(sc.wh()));power.setText(Double.toString(sc.watts()));slots.setText("2");hours.setText("0.5");k.setText("2");render();message("Scenario loaded. Start power preview to observe one request.");}
    private Button button(String name,Runnable action){var b=new Button(name);var graphic=DeviceIcons.tool(name);if(graphic!=null)b.setGraphic(graphic);b.setOnAction(e->{try{action.run();}catch(Exception x){error(x);}});return b;}
    private void message(String s){status.setText(s);}
    private void error(Exception e){message("Error: "+e.getMessage());var a=new Alert(Alert.AlertType.ERROR,String.valueOf(e.getMessage()));a.initOwner(stage);a.showAndWait();}
    private String next(String prefix){String id;do{id=prefix+seq++;}while(design.graph().devices().containsKey(id)||design.graph().links().containsKey(id)||design.graph().ports().containsKey(id+".out")||design.graph().ports().containsKey(id+".in"));return id;}
    private void place(Kind kind){placement=kind;connecting=false;connectFrom=null;message("Click canvas to place "+kind);}
    private void zoom(double factor){zoom=Math.max(.35,Math.min(2.5,zoom*factor));canvas.setScaleX(zoom);canvas.setScaleY(zoom);}
    private void change(Design d){resetPreview();design=d;dirty=true;log.clear();refreshChoices();render();}
    private boolean confirmDiscard(){if(!dirty)return true;var a=new Alert(Alert.AlertType.CONFIRMATION,"Discard unsaved topology changes?",ButtonType.YES,ButtonType.NO);a.initOwner(stage);return a.showAndWait().orElse(ButtonType.NO)==ButtonType.YES;}
    private void replace(Design d){if(!confirmDiscard())return;design=d;file=null;dirty=false;clearSelection();refreshChoices();render();}
    private void clearSelection(){resetPreview();selectedDevice=null;selectedLink=null;connectFrom=null;connecting=false;placement=null;template=null;selectedPath.clear();log.clear();}
    private FileChooser chooser(){var fc=new FileChooser();fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("JyaPRaS design (*.jyp)","*.jyp"));return fc;}
    private void open(){
        var fc=new FileChooser();fc.getExtensionFilters().addAll(new FileChooser.ExtensionFilter("All JyaPRaS scenarios (*.jyp, *.jye)","*.jyp","*.jye"),new FileChooser.ExtensionFilter("Abstract design (*.jyp)","*.jyp"),new FileChooser.ExtensionFilter("Electrical project (*.jye)","*.jye"),new FileChooser.ExtensionFilter("All files","*.*"));
        var initial=Path.of(System.getProperty("jyapras.projectRoot"),"scenarios").toFile();if(initial.isDirectory())fc.setInitialDirectory(initial);
        var f=fc.showOpenDialog(stage);if(f==null)return;
        try{String name=f.getName().toLowerCase(Locale.ROOT);if(name.endsWith(".jye")){
          var project=org.jyapras.sim.electrical.SwitchControl.open(f.toPath());if(!confirmDiscard()||!electrical.discard())return;
          clearSelection();dirty=false;file=null;electrical.loadProject(project);syncedRevision=-1;syncedDesign=design;tabGuard=true;try{workspaces.getSelectionModel().select(cableTab);}finally{tabGuard=false;}
        }else if(name.endsWith(".jyp")){
          var d=Design.open(f.toPath());if(!confirmDiscard()||(workspaces.getSelectionModel().getSelectedItem()==cableTab&&!electrical.discard()))return;
          design=d;file=f.toPath();dirty=false;clearSelection();refreshChoices();syncedDesign=null;tabGuard=true;try{if(workspaces.getSelectionModel().getSelectedItem()==cableTab)workspaces.getSelectionModel().select(graphTab);physicalHost.setCenter(null);graphHost.setCenter(null);var target=workspaces.getSelectionModel().getSelectedItem();(target==physicalTab?physicalHost:graphHost).setCenter(root);setMode(target==physicalTab);}finally{tabGuard=false;}render();message("Opened "+file);
        }else throw new IllegalArgumentException("Choose a .jyp or .jye scenario");}catch(Exception e){error(e);}
    }
    private void save(){try{if(file==null){var f=chooser().showSaveDialog(stage);if(f==null)return;file=f.toPath();}design.save(file);dirty=false;message("Saved "+file);}catch(Exception e){error(e);}}
    private void delete(){if(selectedLink!=null){String id=selectedLink;selectedLink=null;change(design.deleteLink(id));}else if(selectedDevice!=null){String id=selectedDevice;selectedDevice=null;connectFrom=null;change(design.deleteDevice(id));}}
    private void refreshChoices(){var s=source.getValue();var d=load.getValue();source.getItems().setAll(new TreeSet<>(design.sources().keySet()));load.getItems().setAll(design.graph().devices().values().stream().filter(v->v.kind()==Kind.LOAD).map(Device::id).toList());if(source.getItems().contains(s))source.setValue(s);else source.getSelectionModel().selectFirst();if(load.getItems().contains(d))load.setValue(d);else load.getSelectionModel().selectFirst();}
    private void clickDevice(String id){selectedDevice=id;selectedLink=null;if(connecting){if(connectFrom==null){connectFrom=id;message("Origin: "+id+". Select destination.");}else{String origin=connectFrom;connectFrom=null;connecting=false;var dialog=new TextInputDialog("100");dialog.initOwner(stage);dialog.setTitle("New controlled link");dialog.setHeaderText(origin+" -> "+id);dialog.setContentText("Input capacity (W), initial efficiency 0.98:");var value=dialog.showAndWait();if(value.isPresent()){change(design.connect(next("e"),origin,id,.98,Double.parseDouble(value.get())));message("Connected "+origin+" -> "+id);}}}render();}
    private void render(){renderGraph();showInspector();}
    private void renderGraph(){
        canvas.getChildren().clear();visuals.clear();linkVisuals.clear();double width=900,height=600;if(canvasScroll!=null){width=Math.max(width,canvasScroll.getViewportBounds().getWidth()/zoom);height=Math.max(height,canvasScroll.getViewportBounds().getHeight()/zoom);}for(var d:design.graph().devices().values()){width=Math.max(width,d.x()+100);height=Math.max(height,d.y()+100);}canvas.setPrefSize(width,height);
        for(double x=10;x<Math.min(width,2000);x+=24)for(double y=10;y<Math.min(height,2000);y+=24){var dot=new Circle(x,y,.8,Color.web("#d3dce5"));dot.setMouseTransparent(true);canvas.getChildren().add(dot);}
        for(var l:design.graph().links().values())drawLink(l);
        for(var d:design.graph().devices().values())drawDevice(d);
    }
    private void drawLink(Link l){var a=design.graph().device(design.from(l));var b=design.graph().device(design.to(l));drawLinkAt(l,a.x(),a.y(),b.x(),b.y());}
    private void drawLinkAt(Link l,double ax,double ay,double bx,double by){double dx=bx-ax,dy=by-ay,len=Math.hypot(dx,dy);if(len<1)len=1;double ux=dx/len,uy=dy/len;double sx=ax+ux*34,sy=ay+uy*34,ex=bx-ux*34,ey=by-uy*34;
        Color c=selectedPath.contains(l.id())?Color.web("#16803c"):Objects.equals(selectedLink,l.id())?Color.web("#2563eb"):rejectedPath.contains(l.id())?Color.web("#dc2626"):Color.web("#8293a5");var line=new Line(sx,sy,ex,ey);line.setStroke(c);line.setStrokeWidth(selectedPath.contains(l.id())?4:2);var hit=new Line(sx,sy,ex,ey);hit.setStroke(Color.TRANSPARENT);hit.setStrokeWidth(15);var arrow=new Polygon(ex,ey,ex-ux*11-uy*5,ey-uy*11+ux*5,ex-ux*11+uy*5,ey-uy*11-ux*5);arrow.setFill(c);var f=flow.get(l.id());var label=new Label(f==null?String.format(Locale.ROOT,"%s  %.2f W / %.3f",l.id(),l.capacityW(),l.efficiency()):String.format(Locale.ROOT,"%s: %.2f -> %.2f W",l.id(),f.inputW(),f.outputW()));label.setLayoutX((sx+ex)/2-45);label.setLayoutY((sy+ey)/2-24);label.setStyle("-fx-background-color: white; -fx-font-size: 11px;");var group=new Group(line,hit,arrow,label);if(physical){var out=new Circle(sx,sy,4,Color.WHITE);out.setStroke(Color.web("#2563eb"));var in=new Circle(ex,ey,4,Color.WHITE);in.setStroke(Color.web("#0d9488"));Tooltip.install(out,new Tooltip(l.fromPort()));Tooltip.install(in,new Tooltip(l.toPort()));group.getChildren().addAll(out,in);}group.setOnMouseClicked(e->{selectedLink=l.id();selectedDevice=null;render();e.consume();});linkVisuals.put(l.id(),group);canvas.getChildren().add(group);group.toBack();}
    private double coord(double x){return Math.max(40,snapGrid?Math.round(x/24)*24:x);}
    private void updateLinks(String id,double x,double y){for(var l:design.graph().links().values()){if(!design.from(l).equals(id)&&!design.to(l).equals(id))continue;var a=design.graph().device(design.from(l));var b=design.graph().device(design.to(l));canvas.getChildren().remove(linkVisuals.get(l.id()));drawLinkAt(l,a.id().equals(id)?x:a.x(),a.id().equals(id)?y:a.y(),b.id().equals(id)?x:b.x(),b.id().equals(id)?y:b.y());}}
    private void drawDevice(Device d){var color=switch(d.kind()){case SOURCE->"#a66b16";case ROUTER->"#2563eb";case LOAD->"#475569";};var outline=new Circle(0,0,32,Color.web(color,.08));outline.setStroke(Objects.equals(selectedDevice,d.id())?Color.web("#14b8a6"):Color.web(color));outline.setStrokeWidth(Objects.equals(selectedDevice,d.id())?3:1.5);var name=new Label(d.kind().name().substring(0,1));name.setStyle("-fx-font-weight:bold;-fx-font-size:20px;");name.setLayoutX(-7);name.setLayoutY(-15);var type=new Label(d.id()+" / "+d.kind()+ (d.kind()==Kind.SOURCE?String.format(Locale.ROOT,"\n%.1f W available",design.sources().get(d.id()).powerW()):""));type.setLayoutX(-45);type.setLayoutY(35);type.setStyle("-fx-font-size:10px;-fx-font-weight:bold;");var g=new Group(outline,type);if(physical){var icon=DeviceIcons.device(d.id(),d.kind(),58);icon.setLayoutX(-29);icon.setLayoutY(-29);g.getChildren().add(icon);}else g.getChildren().add(name);Tooltip.install(g,new Tooltip(d.id()+" — "+switch(d.kind()){case SOURCE->"Supplies energy within W and Wh budgets";case ROUTER->"Intermediate regulated energy service; no independent switching yet";case LOAD->"Destination: select as request target";}));g.setLayoutX(d.x());g.setLayoutY(d.y());visuals.put(d.id(),g);var origin=new double[2];var moved=new boolean[1];g.setOnMousePressed(e->{origin[0]=e.getSceneX();origin[1]=e.getSceneY();moved[0]=false;e.consume();});g.setOnMouseDragged(e->{if(connecting||placement!=null)return;var p=canvas.sceneToLocal(e.getSceneX(),e.getSceneY());if(Math.hypot(e.getSceneX()-origin[0],e.getSceneY()-origin[1])>4)moved[0]=true;if(moved[0]){g.setLayoutX(coord(p.getX()));g.setLayoutY(coord(p.getY()));if(liveCables)updateLinks(d.id(),g.getLayoutX(),g.getLayoutY());}e.consume();});g.setOnMouseReleased(e->{try{if(moved[0]){selectedDevice=d.id();selectedLink=null;change(design.move(d.id(),g.getLayoutX(),g.getLayoutY()));}else {boolean wasConnecting=connecting;clickDevice(d.id());if(e.getClickCount()==2&&!wasConnecting)configure(d.id());}}catch(Exception ex){error(ex);}e.consume();});canvas.getChildren().add(g);}
    private void configure(String id){var d=design.graph().device(id);var dialog=new Dialog<ButtonType>();dialog.initOwner(stage);dialog.setTitle("Configure "+id);dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK,ButtonType.CANCEL);var name=new TextField(id);var box=new VBox(8,new Label(d.kind()+" — device identifier"),name);var w=new TextField(); var wh=new TextField();if(d.kind()==Kind.SOURCE){var b=design.sources().get(id);w.setText(""+b.powerW());wh.setText(""+b.energyWh());box.getChildren().addAll(new Label("Available power (W)"),w,new Label("Horizon budget (Wh)"),wh);}else if(d.kind()==Kind.LOAD){box.getChildren().add(new Label("Select this load in the request panel to configure demand."));}else{box.getChildren().add(new Label("Transit device; configure capacity and efficiency on each link."));}dialog.getDialogPane().setContent(box);if(dialog.showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK){var updated=DeliveryPreview.rename(design,id,name.getText());if(d.kind()==Kind.SOURCE)updated=updated.budget(name.getText(),new Design.Budget(Double.parseDouble(w.getText()),Double.parseDouble(wh.getText())));selectedDevice=name.getText();change(updated);if(d.kind()==Kind.LOAD)load.setValue(selectedDevice);}}
    private TextField field(String label,String value){var f=new TextField(value);inspector.getChildren().addAll(new Label(label),f);return f;}
    private void showInspector(){inspector.getChildren().clear();inspector.getChildren().add(new Label("PROPERTY INSPECTOR"));
        if(selectedLink!=null){var l=design.graph().link(selectedLink);inspector.getChildren().add(new Label(l.id()+": "+design.from(l)+" -> "+design.to(l)));var cap=field("Input capacity (W)",""+l.capacityW());var eff=field("Efficiency (0 < eta <= 1)",""+l.efficiency());inspector.getChildren().add(button("Apply link settings",()->change(design.linkSettings(l.id(),Double.parseDouble(eff.getText()),Double.parseDouble(cap.getText())))));}
        else if(selectedDevice!=null){var d=design.graph().device(selectedDevice);inspector.getChildren().addAll(new Label(d.id()+" / "+d.kind()),new Label("Ports: "+design.graph().ports().values().stream().filter(p->p.deviceId().equals(d.id())).count()),button("Configure / rename",()->configure(d.id())));if(d.kind()==Kind.LOAD)inspector.getChildren().add(button("Request energy here",()->{load.setValue(d.id());message("Set requested Wh and click Analyze routes.");}));if(d.kind()==Kind.ROUTER){for(var l:design.graph().links().values())if(design.from(l).equals(d.id())||design.to(l).equals(d.id()))inspector.getChildren().add(new Label(l.id()+": "+design.from(l)+" -> "+design.to(l)));}if(d.kind()==Kind.SOURCE){var b=design.sources().get(d.id());var w=field("Source power (W)",""+b.powerW());var wh=field("Horizon budget (Wh)",""+b.energyWh());inspector.getChildren().add(button("Apply source settings",()->change(design.budget(d.id(),new Design.Budget(Double.parseDouble(w.getText()),Double.parseDouble(wh.getText()))))));}}
        inspector.getChildren().addAll(new Separator(),new Label("ANALYSIS REQUEST"),new Label("Source"),source,new Label("Destination"),load,new Label("Requested energy (Wh)"),energy,new Label("Maximum destination power (W)"),power,new Label("Slots"),slots,new Label("Slot duration (hours)"),hours,new Label("Candidate limit K"),k,button("Analyze routes",this::analyze));}
    private void analyze(){resetPreview();if(source.getValue()==null||load.getValue()==null)throw new IllegalArgumentException("Select source and load");int n=Integer.parseInt(slots.getText());if(n<1||n>10000)throw new IllegalArgumentException("Slots must be 1..10000");var r=new EnergyRequest("Q",load.getValue(),Set.of(source.getValue()),Double.parseDouble(energy.getText()),0,n-1,Double.parseDouble(power.getText()));preview=DeliveryPreview.evaluate(design,r,Double.parseDouble(hours.getText()),Integer.parseInt(k.getText()));var result=new StringBuilder("REQUEST: "+r.energyWh()+" Wh to "+r.destination()+"; empty ledger, compatible switch states assumed.\n");for(var c:preview.candidates()){boolean feasible=c.boundWh()>=r.energyWh();result.append(String.format(Locale.ROOT,"%s efficiency=%.4f bound=%.3f Wh %s%n",c.links(),c.efficiency(),c.boundWh(),feasible?"FEASIBLE":"INFEASIBLE"));if(!feasible)rejectedPath.addAll(c.links());}if(preview.chosen().isPresent()){selectedPath.addAll(preview.chosen().get().links());dashboard.setText(String.format(Locale.ROOT,"PLANNED: Source %.3f Wh | Destination %.3f Wh | Loss %.3f Wh",preview.sourceWh(),preview.deliveredWh(),preview.lossWh()));result.append("First feasible route selected. Click Step slot or Play preview to inspect modeled delivery.\n");}else{dashboard.setText("No feasible evaluated route; no modeled delivery");result.append("No feasible evaluated candidate (not a global infeasibility proof).\n");}log.setText(result.toString());render();message("Analysis complete; no resources committed.");}
}
