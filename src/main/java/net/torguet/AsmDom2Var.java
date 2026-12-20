package net.torguet;

import java.io.IOException;

public class AsmDom2Var {
    private final AsmFile domFile;
    private final String resFileName;

    public AsmDom2Var(String domFileName, String resFileName) {
        this.domFile = new AsmFile(domFileName);
        this.resFileName = resFileName;
    }

    public void processDomFile() throws IOException {
        domFile.processVariables();

        System.out.println(domFile.getVariables());

        domFile.replaceVariables();

        /*
        for(String s: domFile.getAllLines()) {
            System.out.println(s);
        }*/


        domFile.writeToFileAfterVariablesReplacement(resFileName);
    }



    public static void main(String[] args) throws IOException {
        AsmDom2Var asmDom2Var = new AsmDom2Var("src/main/resources/t4_camp.s", "src/main/resources/t4_camp_processed.s");
        asmDom2Var.processDomFile();
    }
}
