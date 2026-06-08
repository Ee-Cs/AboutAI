package kp.examples;

import ai.djl.Application;
import ai.djl.MalformedModelException;
import ai.djl.huggingface.tokenizers.HuggingFaceTokenizer;
import ai.djl.modality.Classifications;
import ai.djl.modality.nlp.qa.QAInput;
import ai.djl.repository.zoo.Criteria;
import ai.djl.repository.zoo.ModelNotFoundException;
import ai.djl.repository.zoo.ZooModel;
import ai.djl.training.util.ProgressBar;
import ai.djl.translate.DeferredTranslatorFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.*;
import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.nio.file.Paths;

/**
 *
 */
public class Aaa {
    private static final Logger logger = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());
    /**
     *
     */
    public static void aaa() {
        Criteria<QAInput, String> criteria = Criteria.builder()
                .setTypes(QAInput.class, String.class)
                .optModelPath(Paths.get("model/bert-base-cased-squad2/"))
                .optTranslatorFactory(new DeferredTranslatorFactory())
                .optProgress(new ProgressBar()).build();
        try (HuggingFaceTokenizer tokenizer = HuggingFaceTokenizer
                .newInstance("sentence-transformers/msmarco-distilbert-dot-v5")) {

            logger.info("tokenizer version[{}]", tokenizer.getVersion());
        }
    }

    /**
     *
     */
    public static void bbb() {
        Criteria<Image, Classifications> criteria =
                Criteria.builder()
                        .optApplication(Application.CV.IMAGE_CLASSIFICATION)
                        .setTypes(Image.class, Classifications.class)
                        .optFilter("layers", "50")
                        .optFilter("flavor", "v1")
                        .optFilter("dataset", "cifar10")
                        .build();
        try (ZooModel<Image, Classifications> zooModel = criteria.loadModel()) {
            logger.info("zoo model name[{}]", zooModel.getName());
        } catch (ModelNotFoundException | MalformedModelException | IOException e) {
            throw new RuntimeException(e);
        }
    }

}
