package net.torguet;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class AsmFile {
    private final String fileName;
    private final ArrayList<MultiLineData> multiLineDataArrayList = new ArrayList<>();
    private final HashMap<String, MultiLineData> multiLineDataHashMap = new HashMap<>();
    private final HashMap<String, LabelDescriptor> labelDescriptorHashMap = new HashMap<>();

    private final HashMap<String,String> variables = new HashMap<>();

    private List<String> allLines;

    public AsmFile(String fileName) {
        this.fileName = fileName;
    }

    public String getFileName() {
        return fileName;
    }

    public ArrayList<MultiLineData> getMultiLineDataArrayList() {
        return multiLineDataArrayList;
    }

    public HashMap<String, MultiLineData> getMultiLineDataHashMap() {
        return multiLineDataHashMap;
    }

    public HashMap<String, LabelDescriptor> getLabelDescriptorHashMap() {
        return labelDescriptorHashMap;
    }

    public HashMap<String, String> getVariables() {
        return variables;
    }

    public List<String> getAllLines() {
        return allLines;
    }

    @Override
    public String toString() {
        return "AsmFile{" +
                "fileName='" + fileName + '\'' +
                ", lineDataArrayList=" + multiLineDataHashMap +
                '}';
    }

    public void processFile() throws IOException {
        List<String> lines = Files.readAllLines(Path.of(fileName));

        ArrayList<String> currentElement = new ArrayList<>();
        String firstLabel = null;
        boolean afterLabel = true;

        int i = 0;
        int lineNumberInMultiLineData = 0;
        String line = lines.get(i);
        String nextLine = lines.get(i+1);
        while(i < lines.size()) {
            line = manageEmptyLines(line);
            if (line.startsWith(" ") || line.startsWith("\t")) {
                // normal line
                currentElement.add(line);
                lineNumberInMultiLineData++;
            } else if (line.startsWith(";")) {
                if (afterLabel &&
                        (line.startsWith(";---") || line.startsWith("; ---") ||
                                line.startsWith(";***")  || line.startsWith("; ***")))
                {
                    // changing part
                    if (nextLine.startsWith(";") && currentElement.size()>1) {
                        MultiLineData lineData = new MultiLineData(currentElement, firstLabel);
                        multiLineDataHashMap.put(firstLabel, lineData);
                        multiLineDataArrayList.add(lineData);
                        firstLabel = null;
                        afterLabel = false;
                        currentElement = new ArrayList<>();
                        lineNumberInMultiLineData = 0;
                    }
                }
                // comment
                currentElement.add(line);
                lineNumberInMultiLineData++;
            } else if (!line.isEmpty()) {
                // label
                // get only the label
                String label = getLabel(line);
                if (firstLabel == null) {
                    firstLabel = label;
                }
                currentElement.add(line);
                LabelDescriptor labelDescriptor = new LabelDescriptor(currentElement, lineNumberInMultiLineData, i);
                labelDescriptorHashMap.put(label, labelDescriptor);
                lineNumberInMultiLineData++;
                afterLabel = true;
            }

            i++;
            if (i<lines.size())
                line = lines.get(i);
            if (i+1<lines.size())
                nextLine = lines.get(i+1);
        }

        // last part
        if (currentElement.size()>1) {
            MultiLineData lineData = new MultiLineData(currentElement, firstLabel);
            multiLineDataHashMap.put(firstLabel, lineData);
            multiLineDataArrayList.add(lineData);
        }
    }

    public static String getLabel(String line) {
        String label;
        int min = getLabelEndIndex(line);
        if (min>0) {
            label = line.substring(0,min);
        } else {
            label = line;
        }
        return label;
    }

    private static int getLabelEndIndex(String line) {
        int min = line.indexOf(';');
        int whiteSpace = line.indexOf(' ');
        if (whiteSpace>0) {
            if (min < 0) {
                min = whiteSpace;
            } else if (whiteSpace<min) {
                min = whiteSpace;
            }
        }
        int tab = line.indexOf('\t');
        if (tab>0) {
            if (min < 0) {
                min = tab;
            } else if (tab<min) {
                min = tab;
            }
        }
        return min;
    }

    public void writeToFile(String newFileName) throws IOException {
        try (PrintWriter printWriter = new PrintWriter(new FileWriter(newFileName))) {
            for(MultiLineData multiLineData : this.multiLineDataArrayList) {
                printWriter.println(";--- <<< First Label "+multiLineData.firstLabel+" >>>");
                for(String line : multiLineData.lines) {
                    printWriter.println(line);
                }
                printWriter.println();
                printWriter.println();
                printWriter.println();
            }
        }
    }

    private String manageEmptyLines(String line) {
        for(int i=0; i<line.length(); i++) {
            if (line.charAt(i)!=' ' && line.charAt(i)!='\t')
                // not empty
                return line;
        }
        return "";
    }

    public static void main(String[] args) throws IOException {
        AsmFile asmFile = new AsmFile("src/main/resources/Ville_3.s");
        asmFile.processFile();
        asmFile.writeToFile("src/main/resources/Ville_3_processed.s");

/*
        AsmFile asmFile = new AsmFile("src/main/resources/map_ville1.s");
        asmFile.processFile();
        asmFile.writeToFile("src/main/resources/map_ville1_processed.s");
 */
    }

    public MultiLineData get(String label) {
        return this.multiLineDataHashMap.get(label);
    }

    public LabelDescriptor getLabelDescriptor(String label) {
        return labelDescriptorHashMap.get(label);
    }


    public void processVariables() throws IOException {
        allLines = Files.readAllLines(Path.of(fileName));

        int i = 0;
        String prevLine = allLines.get(i);
        String line = allLines.get(i+1);
        while(i < allLines.size()) {
            int dsb = line.indexOf(".dsb");
            if (dsb > 0) {
                String variable = line.substring(0, dsb);
                variable = variable.strip();

                int dollar = prevLine.indexOf('$');
                if (dollar>0) {
                    String value = prevLine.substring(dollar);
                    int space = value.indexOf(' ');
                    if (space == -1)
                        space = value.indexOf('\t');
                    if (space > 0) {
                        value = value.substring(0, space).toLowerCase();
                        variables.put(value, variable);
                    }
                }
            }

            i++;
            if (i<allLines.size()) {
                prevLine = line;
                line = allLines.get(i);
            }
        }
    }

    public void replaceVariables() {
        int i = 0;
        int nbReplacement = 0;
        String line = allLines.get(i);
        while(i < allLines.size()) {
            int hash = line.indexOf('#');
            int dollar = line.indexOf('$');
            int comma = line.indexOf(';');
            if (dollar>0 && (comma == -1 || dollar<comma)) {
                // not immediate value
                if(hash!=dollar-1) {
                    // it should be an address
                    // search it in the variables
                    String value = line.substring(dollar).toLowerCase();
                    int space = value.indexOf(' ');
                    if (space == -1)
                        space = value.indexOf('\t');
                    if (space > 0) {
                        value = value.substring(0, space);
                    }
                    String variable = variables.get(value);

                    if(variable != null) {
                        // replace it in the line
                        String newLine = line.substring(0, dollar);
                        newLine += ' ' + variable;
                        if (space>0) {
                            newLine += line.substring(space+dollar);
                        }

                        System.err.println("line number: "+i);
                        System.err.println("old line: "+line);
                        System.err.println("new line: "+newLine);
                        allLines.remove(i);
                        allLines.add(i, newLine);

                        nbReplacement++;
                    }
                }
            }
            i++;
            if(i< allLines.size()) {
                line = allLines.get(i);
            }
        }

        System.err.println("*****");
        System.err.println("*****");
        System.err.println(nbReplacement);
        System.err.println("*****");
        System.err.println("*****");
    }

    public void writeToFileAfterVariablesReplacement(String newFileName) throws IOException {
        try (PrintWriter printWriter = new PrintWriter(new FileWriter(newFileName))) {
            for(String line : allLines) {
                printWriter.println(line);
            }
        }
    }
}
