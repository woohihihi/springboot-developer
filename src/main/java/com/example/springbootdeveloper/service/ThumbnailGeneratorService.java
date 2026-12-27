package com.example.springbootdeveloper.service;

import com.example.springbootdeveloper.dto.GeneratorThumbnailRequest;
import com.example.springbootdeveloper.dto.GeneratorThumbnailResponse;
import com.example.springbootdeveloper.dto.UploadResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.image.Image;
import org.springframework.ai.image.ImageModel;
import org.springframework.ai.image.ImagePrompt;
import org.springframework.ai.image.ImageResponse;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.util.Base64;

@Service
public class ThumbnailGeneratorService {
    private final ImageModel imageModel;
    private final PromptTemplate template;
    private final FileStorageService fileStorageService;
    private final RestClient restClient = RestClient.create();

    public ThumbnailGeneratorService(ImageModel imageModel,
                                     FileStorageService fileStorageService,
                                     @Value("classpath:prompts/thumbnail-generator.st") Resource promptResource){

        this.imageModel = imageModel;
        this.fileStorageService = fileStorageService;
        this.template = new PromptTemplate(promptResource);
    }

    public GeneratorThumbnailResponse generateThumbnail(GeneratorThumbnailRequest request){
        String prompt = template.create(request.toMap()).getContents();

        ImageResponse response = imageModel.call(new ImagePrompt(prompt));


        if(response == null || response.getResult() == null || response.getResult().getOutput() == null){
            throw new IllegalStateException("이미지 모델이 결과를 반환하지 않았습니다.");
        }

        Image image = response.getResult().getOutput();
        String base64 = image.getB64Json(); // 사용하는 Spring AI 버전에 따라 메서드명은 다를 수 있음


        /*String imageUrl = image.getUrl();

        if(imageUrl == null || imageUrl.isBlank()){
            throw new IllegalStateException("이미지 모델 응답에 이미지 URL이 없습니다.");
        }*/

        /*byte[] bytes = restClient.get()
                .uri(URI.create(imageUrl))
                .retrieve()
                .body(byte[].class);*/
        byte[] bytes = Base64.getDecoder().decode(base64);

        if(bytes == null || bytes.length == 0){
            throw new IllegalStateException("이미지 URL에서 이미지 데이터를 가져오지 못했습니다.");
        }

        UploadResponse saved = fileStorageService.store(bytes, "thumbnail.png");

        return new GeneratorThumbnailResponse(saved.imageUrl());
    }
}
