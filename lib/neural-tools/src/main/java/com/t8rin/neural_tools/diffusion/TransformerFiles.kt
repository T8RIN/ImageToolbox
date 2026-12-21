/*
 * ImageToolbox is an image editor for android
 * Copyright (c) 2026 T8RIN (Malik Mukhametzyanov)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * You should have received a copy of the Apache License
 * along with this program.  If not, see <http://www.apache.org/licenses/LICENSE-2.0>.
 */

package com.t8rin.neural_tools.diffusion

private val fluxVae = listOf(
    ModelFile(
        "vae/bn.dat", 1_024L,
        "e3c46dfceae8da40910ff11038465e94867ce18257f345be4244e4d25e3270a2"
    ),
    ModelFile(
        "vae_decoder/model.tflite", 101_511_360L,
        "33c02d7c1a5216047f53ecabe8e4278ee42cd5b2db3f59781b69308170c5e2f6"
    ),
    ModelFile(
        "vae_encoder/model.tflite", 71_079_744L,
        "bb5bc5d4d8403f4e09e756fda55c75d3ce6bf49292eb15bfcf8e55973e78c5d7"
    )
)

private val qwenVisionTextEncoder = listOf(
    ModelFile(
        "text_encoder/b0.tflite", 63_362_944L,
        "7da520f4f524725e36211be7bb5696f487805644634fd5221b8a849d8475cca4"
    ),
    ModelFile(
        "text_encoder/b1.tflite", 63_362_944L,
        "234d6ffda470c53cddcd4658054338487117531d6620e2daa1b54b3d5db32d28"
    ),
    ModelFile(
        "text_encoder/b2.tflite", 63_362_944L,
        "08a8950cd4118f07cd928af67d6052afd0a3b217a4c6cfaf74c77f06a93e25cb"
    ),
    ModelFile(
        "text_encoder/b3.tflite", 63_362_944L,
        "c30e62dae12a62f5f83b79c760a49f45c42281abdfbbdb4c4eb8746a3386f73e"
    ),
    ModelFile(
        "text_encoder/b4.tflite", 63_362_944L,
        "15347c7b299cc84989041e11e07d8979f733436c414485b30d941729b8eda344"
    ),
    ModelFile(
        "text_encoder/b5.tflite", 63_362_944L,
        "1a6164b460233df166ddc4b3171693e0c200a1fb98c213edbd6e0bb7daae968c"
    ),
    ModelFile(
        "text_encoder/b6.tflite", 63_362_944L,
        "b8d8d799ef413e6be019965406befc68d482e2e125d137e77fa2a02424282750"
    ),
    ModelFile(
        "text_encoder/b7.tflite", 63_362_944L,
        "7d76020cc6add6768472254546a0d896c9412993fc2fbb0492a4d84a6b593669"
    ),
    ModelFile(
        "text_encoder/b8.tflite", 63_362_944L,
        "c25d728c77f41e29e9025961ed431f48de54e5b80c0c84096b110588669af2f6"
    ),
    ModelFile(
        "text_encoder/b9.tflite", 63_362_944L,
        "d9662fbb63b497b1f488d13ce211add59881ef6ff20cd8b56389a4960030fa26"
    ),
    ModelFile(
        "text_encoder/b10.tflite", 63_362_944L,
        "dd6ef09ef50eb09814ed26ed93e501bed7c33ba3face1861bea11809b27de459"
    ),
    ModelFile(
        "text_encoder/b11.tflite", 63_362_944L,
        "886d08fc5126415faaad577ccd728195a0505f06577c6abe50568a25876833f5"
    ),
    ModelFile(
        "text_encoder/b12.tflite", 63_362_944L,
        "64de31a98026dc375e3aa3de86229ae65faad296e6b068b4b35a4e639fbed47e"
    ),
    ModelFile(
        "text_encoder/b13.tflite", 63_362_944L,
        "d7bd505508d74089ab12bb36aebc640f866bd1c265e3984fd1919d459d30bb92"
    ),
    ModelFile(
        "text_encoder/b14.tflite", 63_362_944L,
        "9e8158a29155416c815cf17dbc367aaf21671ac0be7216959113e38c955bea60"
    ),
    ModelFile(
        "text_encoder/b15.tflite", 63_362_944L,
        "be4b6cc878139f5b124d215c6309492abc3e7e457d29943350c0ee2f45399640"
    ),
    ModelFile(
        "text_encoder/b16.tflite", 63_362_944L,
        "f9aeb03b3be4a47507a5ae4aa8838e837a0907e4f2c785c5850c31f377a81bf3"
    ),
    ModelFile(
        "text_encoder/b17.tflite", 63_362_944L,
        "af6a27dbdbb29a74f4529a96a5c315fe78ac1570c096a358d2e54a98f9aa4a35"
    ),
    ModelFile(
        "text_encoder/b18.tflite", 63_362_944L,
        "e14dda877b2e2fe36f7c1089e9d580fff8f8a00220c5b7de7e8053170c2a6a0c"
    ),
    ModelFile(
        "text_encoder/b19.tflite", 63_362_944L,
        "eb61de7463d5d0bed18ef9175d0b33b5ca3b4ad2c28ff6a8dfb026cdddceeb68"
    ),
    ModelFile(
        "text_encoder/b20.tflite", 63_362_944L,
        "9d3102ccb3f94f2c11b30887f31670caa41c8e66435cd00225899b4c729500f2"
    ),
    ModelFile(
        "text_encoder/b21.tflite", 63_362_944L,
        "6e4ddca61ada5b44b6119b8448732eaef1e096602a2651c1e2f263f9429caeb3"
    ),
    ModelFile(
        "text_encoder/b22.tflite", 63_362_944L,
        "a1b4dba711da97cd545515fbbc475580c3fc4003648305c7b7b87bb7ddacc4b9"
    ),
    ModelFile(
        "text_encoder/b23.tflite", 63_362_944L,
        "8bc56edc6753c1c55f6258250e19f23a1be4b9e5c55fb8bd991ea5810a67efd2"
    ),
    ModelFile(
        "text_encoder/b24.tflite", 63_362_944L,
        "f89168ac5eeb7aa657fca906662cff199cdf1b75439305ea21677b1e85381ee8"
    ),
    ModelFile(
        "text_encoder/b25.tflite", 63_362_944L,
        "e17598e26a69fe2c916d723f6aeef0c4e6e57e5fa84497dff93a5e830d576775"
    ),
    ModelFile(
        "text_encoder/b26.tflite", 63_362_944L,
        "891651f20c6b6455747494e6b6d5e23b139d419f1728fdc47da37dd94e9a6074"
    ),
    ModelFile(
        "text_encoder/b27.tflite", 63_362_944L,
        "94e0665970388f0352f7063274f0a49a3f6fb8c858b4df0d63103bc3148d007f"
    ),
    ModelFile(
        "text_encoder/b28.tflite", 63_362_944L,
        "290f13b512d292261868f812bcf2811d33e119099d4933ba69f75e34537525d9"
    ),
    ModelFile(
        "text_encoder/b29.tflite", 63_362_944L,
        "30d11fc9ebf2e9738218385f63784938a90f10497f64e2abd026bb28b71e3203"
    ),
    ModelFile(
        "text_encoder/b30.tflite", 63_362_944L,
        "9ad61953c84d8b97312f2a665f9c751678d1d279302c6cde0949ca51d390402a"
    ),
    ModelFile(
        "text_encoder/b31.tflite", 63_362_944L,
        "56b5dacb1faa1376a9356a2fca9b34cc26bf20fef2e3049d60314c680d7d9ce9"
    ),
    ModelFile(
        "text_encoder/embed.tflite", 777_913_024L,
        "fd21cd6082451d77e8bde8b8b7cfe3cc57ee2019a27bb822833cb02d83dc63ab"
    ),
    ModelFile(
        "tokenizer/tokenizer.json", 7_032_403L,
        "a5d85b6dcc535e6b93115a9ef287e6132fdbf30270da6218194ba742261173c7"
    )
)

private val qwenEncoders = listOf(
    ModelFile(
        "text_encoder/embed_tokens_q4.tflite", 323_323_456L,
        "0d1e0a64061d393ac00c0f1446ee3a391209bc09fd1b12a1af7357acaff0f56a"
    ),
    ModelFile(
        "text_encoder/layer_00_q4f16.tflite", 102_866_624L,
        "8c35cff74bd7c6115e4c48db39c3d7e76c360e5c5d14affd458ffa49827f40c3"
    ),
    ModelFile(
        "text_encoder/layer_01_q4f16.tflite", 102_866_624L,
        "18e101e5b87bd8bae2330b0679c416f8a3269acee9426ccc1119bafe4a0cbf02"
    ),
    ModelFile(
        "text_encoder/layer_02_q4f16.tflite", 102_866_624L,
        "2d5e9725ef67a1f563c7ee55cc8866ac6a5eff442d89a3f17f0d445a82d24e37"
    ),
    ModelFile(
        "text_encoder/layer_03_q4f16.tflite", 102_866_624L,
        "60cbf5698552b1a1e1611c17fad769800b7bb282afe45e2833edbd540cf549a8"
    ),
    ModelFile(
        "text_encoder/layer_04_q4f16.tflite", 102_866_624L,
        "a93eed585623affb398ecc69bcc4ca08536b36e566b5e1c2cba907fb850ab1ec"
    ),
    ModelFile(
        "text_encoder/layer_05_q4f16.tflite", 102_866_624L,
        "1850e15899358d29626265fe3855751b8bf9a4580b1e87c4623a767a3b3e9d3e"
    ),
    ModelFile(
        "text_encoder/layer_06_q4f16.tflite", 102_866_624L,
        "4d617101a2aa86c263b8fd8292da2005aae4ba4c895f4217514152f89aa51540"
    ),
    ModelFile(
        "text_encoder/layer_07_q4f16.tflite", 102_866_624L,
        "a916dba5a414ad8475462fa3433e65ca907dd338cbb99d4b037fff8c24cb3d05"
    ),
    ModelFile(
        "text_encoder/layer_08_q4f16.tflite", 102_866_624L,
        "914db32667b545b15167955ea81337e16835de0e83c1a1e2acdd1f2e228eda95"
    ),
    ModelFile(
        "text_encoder/layer_09_q4f16.tflite", 102_866_624L,
        "a00460dc0c81a2bbed6c09a032280d6476472cad6bb20beb84c1c8dee577b662"
    ),
    ModelFile(
        "text_encoder/layer_10_q4f16.tflite", 102_866_624L,
        "f257a150f87e78a2ee273a7534412919dd79c9925e2d0b6942deed6df4447f4f"
    ),
    ModelFile(
        "text_encoder/layer_11_q4f16.tflite", 102_866_624L,
        "6159c495653d5932246c120c6ae98a98ed9b35354d2fdf8788c3fff1ce8252ce"
    ),
    ModelFile(
        "text_encoder/layer_12_q4f16.tflite", 102_866_624L,
        "a593dcea708c65e55a6dbeac668a552c1747f61338b06dbf18180631263cb4da"
    ),
    ModelFile(
        "text_encoder/layer_13_q4f16.tflite", 102_866_624L,
        "81f6f5f505ed3b8b091c1119eef56ec420749d76c22357554febb53066ebbaa7"
    ),
    ModelFile(
        "text_encoder/layer_14_q4f16.tflite", 102_866_624L,
        "d3e00f629b064d3a533dc5ad6f4d2a5135a522c15ddd7b9cdcc056a2cf1d620a"
    ),
    ModelFile(
        "text_encoder/layer_15_q4f16.tflite", 102_866_624L,
        "02ef3b2bf0d9e51cf92b79b44971cf9e219af029c3edbe3232e4fdef0b35573b"
    ),
    ModelFile(
        "text_encoder/layer_16_q4f16.tflite", 102_866_624L,
        "49a6a0ad2f1b029cc054a7adc08778b60a1f4e27f1289e4d56176db1d9fd16d8"
    ),
    ModelFile(
        "text_encoder/layer_17_q4f16.tflite", 102_866_624L,
        "4304824305083c347b20472a03cc6652329d6b00514d357155f36d7d5dae17dd"
    ),
    ModelFile(
        "text_encoder/layer_18_q4f16.tflite", 102_866_624L,
        "86aa24209d9df56a417d737dbbf70221eee55957e79b2751017a712b9a5e279a"
    ),
    ModelFile(
        "text_encoder/layer_19_q4f16.tflite", 102_866_624L,
        "f985c1d579614b4908f3835dea9e03e00c05de51710cc042790ff294b5fea9d6"
    ),
    ModelFile(
        "text_encoder/layer_20_q4f16.tflite", 102_866_624L,
        "153711d39305469e679a4cb8cf0973d7b28930b036cbeabbd075366584be6535"
    ),
    ModelFile(
        "text_encoder/layer_21_q4f16.tflite", 102_866_624L,
        "b0e397dbdb92d71eccba546d27f42cc149e9235361f3abce3e29ad031bb0558b"
    ),
    ModelFile(
        "text_encoder/layer_22_q4f16.tflite", 102_866_624L,
        "f8c3bacc580c01155464888410be24877ec50853a6982800cad8efdd1333ca23"
    ),
    ModelFile(
        "text_encoder/layer_23_q4f16.tflite", 102_866_624L,
        "0668d0c54b78f878b6e8aba0ad0fedeb74838971b5194778520179d1a7eac392"
    ),
    ModelFile(
        "text_encoder/layer_24_q4f16.tflite", 102_866_624L,
        "2825613433e14e5e75271df2b49e62cdf0c04c175177e5c13b3ea9b099f25337"
    ),
    ModelFile(
        "text_encoder/layer_25_q4f16.tflite", 102_866_624L,
        "8ab529eceb3112b1a61debee008e64cbd0dee671f55f2ca97d3c5df7036c22e4"
    ),
    ModelFile(
        "text_encoder/layer_26_q4f16.tflite", 102_866_624L,
        "f6b9088f545dc0b85a065a27e180a631b552ddf1ec11c6ddce4d2f1001b8adbb"
    ),
    ModelFile(
        "text_encoder/layer_27_q4f16.tflite", 102_866_624L,
        "7318bb2ee466cfb8af4e224e8a24a792326fb8298f0bf3d81864a516900b963b"
    ),
    ModelFile(
        "text_encoder/layer_28_q4f16.tflite", 102_866_624L,
        "4e1855e676a89044f10212783d743328f9a1a1fca64413df46250752e4635687"
    ),
    ModelFile(
        "text_encoder/layer_29_q4f16.tflite", 102_866_624L,
        "fdcb4e78e0cee1227707971da96214a1e5e6d228787926ad54484ef812e3a0a1"
    ),
    ModelFile(
        "text_encoder/layer_30_q4f16.tflite", 102_866_624L,
        "6e5e5ecc622afb4de2490d94c18b061b2500d1688b2a7362f0d5766728fef9cb"
    ),
    ModelFile(
        "text_encoder/layer_31_q4f16.tflite", 102_866_624L,
        "19918d0f7ad3c62ddc69cce59b3f5878d0b68dea8243123dda8ba92eb7a15dc2"
    ),
    ModelFile(
        "text_encoder/layer_32_q4f16.tflite", 102_866_624L,
        "bd1bf5423c1c3fef601626ad648ca40879a71c5ac8069bced49fb5b7b054c3f2"
    ),
    ModelFile(
        "text_encoder/layer_33_q4f16.tflite", 102_866_624L,
        "6c62336e40a2a43ae2deca7d327fc5aa77a3f1b2764d6f4a8ff27a1964e9aa7e"
    ),
    ModelFile(
        "text_encoder/layer_34_q4f16.tflite", 102_866_624L,
        "38df110508710c87bd35b218177ca6a7d904acb9ec57cc1e37100ae218f4d5d0"
    ),
    ModelFile(
        "text_encoder/layer_35_q4f16.tflite", 102_866_624L,
        "bd7f7d247ed595753249b16d048507fd8d77f5f11c1dcf0b50e11603f4804376"
    ),
    ModelFile(
        "text_encoder/vision/part0.tflite", 147_086_912L,
        "99dbaf963019b59b6318e257d0e010bc40817c430c16020632c1597cb9bae6bb"
    ),
    ModelFile(
        "text_encoder/vision/part1.tflite", 142_136_512L,
        "82a0670a607eda890e630d6bde5f732249f0e20c60a8865702d872b2dd854f28"
    ),
    ModelFile(
        "text_encoder/vision/part2.tflite", 152_123_008L,
        "466075b3f2d2b3af681fd65b9a3deb886278f929b1ede059439176caa22b1c37"
    ),
    ModelFile(
        "text_encoder/vision/part3.tflite", 142_136_576L,
        "c5cce180d4b6e6afa99bcc53d0e834e8088ea53796e579d8fb6d914da1e98c58"
    ),
    ModelFile(
        "text_encoder/vision/part4.tflite", 152_123_008L,
        "3748d0c7be7d8d24d7e84c22633d32761c244bdaac8d2c150755829fb3637aea"
    ),
    ModelFile(
        "text_encoder/vision/part5.tflite", 142_136_576L,
        "e497da2af028f13d55c7c5bff643ab6277126983f9e1f463f5d45417a565542e"
    ),
    ModelFile(
        "text_encoder/vision/part6.tflite", 152_123_008L,
        "21aeca1a10629c8be7479caaa82702387de732ef4346a8edc49ab8fc4a3eea5b"
    ),
    ModelFile(
        "text_encoder/vision/part7.tflite", 130_750_464L,
        "ff613bb6e30b959655169fbeaef4fd8fecad7d840afe6d99f07a5decf4c3d644"
    ),
    ModelFile(
        "tokenizer/tokenizer.json", 11_422_654L,
        "aeb13307a71acd8fe81861d94ad54ab689df773318809eed3cbe794b4492dae4"
    ),
    ModelFile(
        "vae/decoder_model_fp16.tflite", 15_318_080L,
        "9285befac155e85b0e711ff2ce88601caf7844e600a2046460191ddb25446ea6"
    ),
    ModelFile(
        "vae/encoder_model_fp16.tflite", 15_320_064L,
        "ed25c79694814f9c38f1af07e1c81719c907c62670559de64e4fca8a7351397b"
    )
)

internal val flux2Klein4BFiles = fluxVae + listOf(
    ModelFile(
        "text_encoder/part0.tflite", 904_639_168L,
        "cb1ae6da1bb638da0ea15a0dc3c363a4de3bf21eece65e5e7e6c29f170a5f342"
    ),
    ModelFile(
        "text_encoder/part1.tflite", 903_519_488L,
        "fcea0489adcfd08b7f1002593c34440fe3d1faad3a884d11aee10aa0caaa4af2"
    ),
    ModelFile(
        "text_encoder/part2.tflite", 680_489_728L,
        "c1b446e130df21a35af64d16c9753d19799736d7a1231b84d2a7eac2d90fca50"
    ),
    ModelFile(
        "tokenizer/tokenizer.json", 11_422_650L,
        "be75606093db2094d7cd20f3c2f385c212750648bd6ea4fb2bf507a6a4c55506"
    ),
    ModelFile(
        "transformer/part0.tflite", 626_784_000L,
        "fad8454b75fe0ab91f840a9006742fd2d8ddc51d10a81fb3aa08b31189ee735b"
    ),
    ModelFile(
        "transformer/part1.tflite", 615_819_584L,
        "a47822fb77e2d3a288cf39fa199ea52f7bc9ebfdb5857f2b2a7b4ac8b27e939b"
    ),
    ModelFile(
        "transformer/part2.tflite", 615_581_888L,
        "b598b1c8b41ca950cf70cd7b08b5a16ee98805b07eba785a12a6a2f69918361b"
    ),
    ModelFile(
        "transformer/part3.tflite", 807_512_512L,
        "a5809c4ec46cd876372b388adf7a01f2a51a0b9c9367f7332a5081c97b4456b9"
    )
)

internal val flux2Klein9BFiles = fluxVae + listOf(
    ModelFile(
        "text_encoder/part0.tflite", 1_270_999_040L,
        "8b40ef9a4ab81da334af8b55a9c80666282df569135f452b48f8a74b7a422211"
    ),
    ModelFile(
        "text_encoder/part1.tflite", 699_396_352L,
        "ed9d2b44d2eb92d5ce164675f62e097a83ec5e84f0f9c632b707723449c3eaf7"
    ),
    ModelFile(
        "text_encoder/part2.tflite", 631_107_456L,
        "184c77d81e5d4183fad9998096e3ee09f237039f62e90283288f2bab1d6a3937"
    ),
    ModelFile(
        "text_encoder/part3.tflite", 699_396_480L,
        "745334211408bcd4428e9a78dfcf64d7eef63329bebcef3599e92f22b85b592b"
    ),
    ModelFile(
        "text_encoder/part4.tflite", 631_107_456L,
        "7a031ecb08c2b0df3265351581302899ea4a08ef7dc9cf3bde22e93ce5004bf8"
    ),
    ModelFile(
        "text_encoder/part5.tflite", 578_442_368L,
        "ac61a8280b68ad7f878a5da51ba449d443ff5ce46230f07e90944ba5d1367511"
    ),
    ModelFile(
        "tokenizer/tokenizer.json", 11_422_654L,
        "aeb13307a71acd8fe81861d94ad54ab689df773318809eed3cbe794b4492dae4"
    ),
    ModelFile(
        "transformer/part0.tflite", 1_290_450_560L,
        "e5575da7aaaff7b7a73ca251e881e60009b619bb79fc57c2cf566877c9ee8ba7"
    ),
    ModelFile(
        "transformer/part1.tflite", 2_009_361_344L,
        "afdd5211bc3ebe506a854477f250e9102bd8f10d3108a9c79658af4de7d53368"
    ),
    ModelFile(
        "transformer/part2.tflite", 683_457_472L,
        "94723e05dd1c3b84f68a75639d76463dfa1f6fe5b5d02892be975f102bad7b07"
    ),
    ModelFile(
        "transformer/part3.tflite", 683_491_200L,
        "e6176a9b44aa5665560cdf67db9b7387ce63da1781b11c68ad739b95fa55dd7d"
    ),
    ModelFile(
        "transformer/part4.tflite", 683_491_200L,
        "446f23e52f41e0a96472afbf1dc1ec950943df08a5a8a81eaa328a6665636a4d"
    ),
    ModelFile(
        "transformer/part5.tflite", 683_491_200L,
        "4bbf0f5b4b2154fbe238bd609b52afddeeb2370cda2adf6877569b9460f64ed0"
    ),
    ModelFile(
        "transformer/part6.tflite", 683_145_216L,
        "d2631e7639f4b92a9095612883980e6f3f72171fd78d05457a7b5914c5d6a17a"
    )
)

internal val flux3KleinFiles = fluxVae + qwenVisionTextEncoder + listOf(
    ModelFile(
        "transformer/head.tflite", 38_575_616L,
        "469fb4ab00225a9be551cdc79bdf3f6e4918d7404af337e60f2c3486b3064743"
    ),
    ModelFile(
        "transformer/image.tflite", 799_488L,
        "6ec00459c7132b56a4290c400c8ce6cb311086cc8530eb3edf711eb756b49e30"
    ),
    ModelFile(
        "transformer/image0.tflite", 76_986_752L,
        "4cfdb4d94b3ad9ee6fc34e906a9c59d4249b13701d4e622c0ed6612665952125"
    ),
    ModelFile(
        "transformer/image1.tflite", 76_986_752L,
        "45c616930222dfbdf9eb5fb62acdb8ced19684e123f44f1831acceaa1ffcf774"
    ),
    ModelFile(
        "transformer/image2.tflite", 76_986_752L,
        "376f3f9b6f712b99cc6899d6f9808df1e6736911434e9d09d394f5404ca3d0ba"
    ),
    ModelFile(
        "transformer/image3.tflite", 76_986_752L,
        "71d52ab61cb40e3ebb270eb6ec2255332a4a330713fd8f2e2a49cd93daf6bc21"
    ),
    ModelFile(
        "transformer/image4.tflite", 76_986_752L,
        "0027c89255eacf56faa8be3cd386d63edf56ffee34a82cc26dfec9a100f47187"
    ),
    ModelFile(
        "transformer/image_cond.tflite", 799_488L,
        "6b81f35ee24fe3467ed54eee98de60f7ebab96d0d48d66eb3f4d8e144965dfd9"
    ),
    ModelFile(
        "transformer/image_cond0.tflite", 76_986_752L,
        "e9ea1a00ab244271539d321d365253d8e6c790e31e62a3b7f17ca3ab9048b381"
    ),
    ModelFile(
        "transformer/image_cond1.tflite", 76_986_752L,
        "dd355fbe2cfe464abab9b03650c8d65503cfb38b6bcd117ec7f351ee24614bf7"
    ),
    ModelFile(
        "transformer/image_cond2.tflite", 76_986_752L,
        "5b297ca028a68a1a45bb604a35dd48620f5276795a1051727a9b29fa9a8b8a66"
    ),
    ModelFile(
        "transformer/image_cond3.tflite", 76_986_752L,
        "ba18838beab3e1b27aa161b1a97acd90e9cee2d01d4f8d58eb45569fda19b706"
    ),
    ModelFile(
        "transformer/image_cond4.tflite", 76_986_752L,
        "c0f2f6e67ad8f023922e8aa388a6f9798c58f039a4ba95347fc6ec46241668f7"
    ),
    ModelFile(
        "transformer/joint0.tflite", 76_986_752L,
        "d7e570b17ea4fca84ce0c93fc1ac6bab4ef8dabf243086083530e1b6d8fdbd36"
    ),
    ModelFile(
        "transformer/joint1.tflite", 76_986_752L,
        "5ba73ed348dde82fb038d84db4289be693d73403e2745e3892a0a9605505e90f"
    ),
    ModelFile(
        "transformer/joint2.tflite", 76_986_752L,
        "fab737f2965ab9c6bd6a05eff7ae5e74be8b244827d6dc0a89076feb88c748c4"
    ),
    ModelFile(
        "transformer/joint3.tflite", 76_986_752L,
        "15e3de16e4ad77b2b26ba09af4c8c18076907cc2fb58f4eff0361be2da4b9cf9"
    ),
    ModelFile(
        "transformer/joint4.tflite", 76_986_752L,
        "96e5a754bb1c707abe2e136de00a3c3301f1249e298211051de9550c984fd9ac"
    ),
    ModelFile(
        "transformer/joint5.tflite", 76_986_752L,
        "f0311ca8feb5c8387db5afca71c71de8b4e4f2b8069f757a8e8a82f16638c98f"
    ),
    ModelFile(
        "transformer/joint6.tflite", 76_986_752L,
        "f44c6e1e56b430202a7454e2c8e307302dbe34e93b4f8202794cc40ede6e96ae"
    ),
    ModelFile(
        "transformer/joint7.tflite", 76_986_752L,
        "62b2c9ebf3ba1b9c8dbd7cb249f22aca9a3d74e53eb14bbec5d8a049b1f479ca"
    ),
    ModelFile(
        "transformer/joint8.tflite", 76_986_752L,
        "21066a6c9575d37acaec8de942a082ceef1b23b8db5c26e84444bbce332b6736"
    ),
    ModelFile(
        "transformer/joint9.tflite", 76_986_752L,
        "e8e06010c5cdcdecb6cbc4eca2031ce23e9899f9a83441077f023e000f9407b0"
    ),
    ModelFile(
        "transformer/joint10.tflite", 76_986_752L,
        "fd7e07ea111dc26d113df16699a95dcb2b54042e90998d76fd331450082830a0"
    ),
    ModelFile(
        "transformer/joint11.tflite", 76_986_752L,
        "c11e4d97b0040e78e80070b891db652c515536c26a3494d5747ca8f4fb55084d"
    ),
    ModelFile(
        "transformer/joint12.tflite", 76_986_752L,
        "d660080f1dcb29d6950b49e1a6c2b0799cf4fdc0483255d0407aef79d0aa3c94"
    ),
    ModelFile(
        "transformer/joint13.tflite", 76_986_752L,
        "9ebdcbef6272922838a03c3bd457664719d4fa2be83057c5ed2865c4052fd0b0"
    ),
    ModelFile(
        "transformer/joint14.tflite", 76_986_752L,
        "60f39f3232d4a41198038460fb355b1bd2cf150b81f7dffb2ba5eea368008c59"
    ),
    ModelFile(
        "transformer/joint15.tflite", 76_986_752L,
        "f1a6735ac6d7e4810ccfe0734e2d958868378a135ddd3f7cd4fd3ee30e97b7dc"
    ),
    ModelFile(
        "transformer/joint16.tflite", 76_986_752L,
        "ccdb5966ebdf4a70298b9a27d550adacfc84f07907941227e7554d76aa89067f"
    ),
    ModelFile(
        "transformer/joint17.tflite", 76_986_752L,
        "ac1732c29b1867d1eac55b5ce1fcd53a7f2ffb169f7cf34a1da4271da2fca4ea"
    ),
    ModelFile(
        "transformer/joint18.tflite", 76_986_752L,
        "c6d8c1350c172445596628a917ae82c7b14d780ebd715cb8a270625f0f53a7a7"
    ),
    ModelFile(
        "transformer/joint19.tflite", 76_986_752L,
        "1f705e32b8edd6f6abfffae8cae3a6bf72f9fad5b4854b67e0fbb532cf9b24af"
    ),
    ModelFile(
        "transformer/joint20.tflite", 76_986_752L,
        "3a02d2a95bb331b744a49ae5fcb585aad7bbd713ce608b4875d82d501e2db676"
    ),
    ModelFile(
        "transformer/joint21.tflite", 76_986_752L,
        "431c908201e20d6568c16e18e3e587e39bb8a7b818bed91fb61d3ec3b3cb285a"
    ),
    ModelFile(
        "transformer/joint22.tflite", 76_986_752L,
        "cdaf507be00b9668e7e0b4023139ebebc6e0269b02eecd8b5bc9a3b34187ba9c"
    ),
    ModelFile(
        "transformer/joint23.tflite", 76_986_752L,
        "85b5ffd93b27c7b06b604fa3f33c78dd9d27bb16cac6d2315259149a7ba6486b"
    ),
    ModelFile(
        "transformer/joint24.tflite", 76_986_752L,
        "23019759abcaca37cd47491a9ed4fe6bf5088031602d57901508aacd215e880b"
    ),
    ModelFile(
        "transformer/joint25.tflite", 76_986_752L,
        "09823bbfa77d10db243b8343f895515977594759e57c20d3258a80b9f6724d76"
    ),
    ModelFile(
        "transformer/joint26.tflite", 76_986_752L,
        "96db959d980207cfd7f9086e6f793986e364f10111123f5aa3831bad6f573510"
    ),
    ModelFile(
        "transformer/joint27.tflite", 76_986_752L,
        "cac687f957c4f49188513afd21105007abdb8d3c45e1a68a2cb1a3cd98ef004a"
    ),
    ModelFile(
        "transformer/time.tflite", 380_909_440L,
        "26212e6df167f7e7b5ccfa019e0d8299b8222b6d6369346454abb699f2d3091a"
    ),
    ModelFile(
        "transformer/txt.tflite", 39_347_840L,
        "58a710a0c25da2a48e28196765fe85d37a7faac09a799500c09d3c2e6529fb31"
    ),
    ModelFile(
        "transformer/txt0.tflite", 76_986_752L,
        "38057b4c0140d4ee7261eb4136621578e29b88f45483af2b6fa30541fb074bde"
    ),
    ModelFile(
        "transformer/txt1.tflite", 76_986_752L,
        "4827e2b651780ce577b3ec85026b7e79a96db3ee30e342e76579897bfc3078ae"
    ),
    ModelFile(
        "transformer/txt2.tflite", 76_986_752L,
        "d447c220d7e7eea6171c61f55586806e927d775070c8b95adead4af8943b90f4"
    ),
    ModelFile(
        "transformer/txt3.tflite", 76_986_752L,
        "7d0858675a9432b5b9b9dff0de9434a3190e0de7e908a55fc1c876fa74ddbd1c"
    ),
    ModelFile(
        "transformer/txt4.tflite", 76_986_752L,
        "74dc53fd84b842bc7824287c28ef1aecd549d2b44adad77c48228498bcde67c7"
    )
)

internal val zImageTurboFiles = listOf(
    ModelFile(
        "text_encoder/part0.tflite", 794_927_296L,
        "8900db28bf3ca4a1e760cf47bcc2d1f576154078efaae3fd1c4515e33a9a174f"
    ),
    ModelFile(
        "text_encoder/part1.tflite", 633_608_512L,
        "ddd5b2a06bb0dc0adb42a8a273617b5df23628eb43058bebc0d5b593e54cb8fa"
    ),
    ModelFile(
        "text_encoder/part2.tflite", 633_608_704L,
        "57afb5a22d14749f1f29ba015780ab8e2ae99c277d679ad587ac16efd73c926f"
    ),
    ModelFile(
        "text_encoder/part3.tflite", 933_936_064L,
        "311d0ef95e1d2156bc9f30c7b7dbf2ab8046b1b55abd176e463cb383971557d6"
    ),
    ModelFile(
        "tokenizer/tokenizer.json", 11_422_654L,
        "aeb13307a71acd8fe81861d94ad54ab689df773318809eed3cbe794b4492dae4"
    ),
    ModelFile(
        "transformer/part0.tflite", 647_371_136L,
        "4b91f08bf33cf023f4269546745631f6116d2c8d870b6877987d1305c32b1d39"
    ),
    ModelFile(
        "transformer/part1.tflite", 665_940_288L,
        "6441d9bb1b78d47924cb5f7f8cacdeada8d074dfa5b8a8812674f50893fa7b7a"
    ),
    ModelFile(
        "transformer/part2.tflite", 665_940_288L,
        "34425204873f4d50f18650efbea76ac3dd6d8f8c5ee1e65298e5403f35427700"
    ),
    ModelFile(
        "transformer/part3.tflite", 665_940_288L,
        "ee295e9a502585d5b032ab030f3f4ff6a7dae28901128b4a42a1dfad34c45d3d"
    ),
    ModelFile(
        "transformer/part4.tflite", 665_940_288L,
        "2d3a7f544453c9377256ab18584e55eb77f90a1f513a332c36cf325259794b1d"
    ),
    ModelFile(
        "transformer/part5.tflite", 555_139_584L,
        "d388312126ca800cd836b6c558c50f1ce281ae27c15d770dc644de2d59774520"
    ),
    ModelFile(
        "vae/decoder32.tflite", 198_264_000L,
        "2ba45e31619dcaf92b060f45904298d175ce5e1c221657ffbf9f1cb5e127ba14"
    ),
    ModelFile(
        "vae/encoder.tflite", 137_158_144L,
        "e5feaaed3d1ca0fc9a70939c1d7c45ca5340a289ddaf41840c502af782eddb46"
    )
)

internal val krea2TurboFiles = qwenVisionTextEncoder + listOf(
    ModelFile(
        "text_encoder/b32.tflite", 63_362_944L,
        "8848a44b5c891a38120d8632da25bfb48d97c3ff6731d1ceebd8ab5baa4d721c"
    ),
    ModelFile(
        "text_encoder/b33.tflite", 63_362_944L,
        "1ddfd0c9be759147e1e99902df09c8512b67a276b98edc8b1acb25d326ff549b"
    ),
    ModelFile(
        "text_encoder/b34.tflite", 63_362_944L,
        "1bc3b29794c61e1f56ed2614fb0b494a8ae081685c8f7140a53db980295737f0"
    ),
    ModelFile(
        "transformer/b0.tflite", 272_029_376L,
        "d8eda270f64d019e08b87623800839ef249ff94271fc7e465075ee7fafb7ec40"
    ),
    ModelFile(
        "transformer/b1.tflite", 272_029_376L,
        "e0c34e2c042dd64118061dda81671c60c20fda1f56f01d95ea0461dc9baf2cb2"
    ),
    ModelFile(
        "transformer/b2.tflite", 272_029_376L,
        "02686dec0da11af59d935fd0af67eb91e82e9dc6ac67c556f219f0916545b862"
    ),
    ModelFile(
        "transformer/b3.tflite", 272_029_376L,
        "568e609efabd34a0da2bc9e207275fecb1407eccaa93dcd326dbaa2cae575733"
    ),
    ModelFile(
        "transformer/b4.tflite", 272_029_376L,
        "47a42657ace33c8f5ab08c16c6148e631edc38a5c8f187ec258108d2314c128a"
    ),
    ModelFile(
        "transformer/b5.tflite", 272_029_376L,
        "df382f719ce7ee2f383724d7dd5fcda6cdd0a1dbe1df02130b3ac9e260a890d6"
    ),
    ModelFile(
        "transformer/b6.tflite", 272_029_376L,
        "329f548d3ef044ab8f4f163d50f2154eb45887a23193ca0bbf9bbdd289740dbe"
    ),
    ModelFile(
        "transformer/b7.tflite", 272_029_376L,
        "e3c766611e39953ae81f70547d55aa82335ae49181edbf01c04ca2c4cbc27278"
    ),
    ModelFile(
        "transformer/b8.tflite", 272_029_376L,
        "b438838bbc1ba607d682523c98911c44e628f541a3f0b199aabcda26863810cc"
    ),
    ModelFile(
        "transformer/b9.tflite", 272_029_376L,
        "58bafd7e404ec2604dcbf596f7790991c89005187fe4ced451558d3b596fb9d7"
    ),
    ModelFile(
        "transformer/b10.tflite", 272_029_376L,
        "374839fe076ed3361be962780bc3694a2d1fccde670f6fe175a59e7446cb423c"
    ),
    ModelFile(
        "transformer/b11.tflite", 272_029_376L,
        "768983917a8fa7c5a67a183834bc4c199617741f35ba0f54141f58e01f35c1c3"
    ),
    ModelFile(
        "transformer/b12.tflite", 272_029_376L,
        "71efc2ae58d25cf740120124211328e944119b634c27607a16841075c615384c"
    ),
    ModelFile(
        "transformer/b13.tflite", 272_029_376L,
        "f21714ce15d74d3d021be1997ec7914efaf712938fe391042afe193404f84f40"
    ),
    ModelFile(
        "transformer/b14.tflite", 272_029_376L,
        "973c00eafdb7c05b8e037393056bfb6eee27dc6cb4d39df38f3ffb270a3a0745"
    ),
    ModelFile(
        "transformer/b15.tflite", 272_029_376L,
        "f49029094cfce73e9cd9c7d267f0fa8819ecf87f139616ce2285c6f55622068d"
    ),
    ModelFile(
        "transformer/b16.tflite", 272_029_376L,
        "625f599abcd901812724551712adef753353897060557b7d7164c28fd43534a1"
    ),
    ModelFile(
        "transformer/b17.tflite", 272_029_376L,
        "01d4d24526f5b8d582544d1c2c29e7822ac034bb962ad158eed90c1c3d3e202f"
    ),
    ModelFile(
        "transformer/b18.tflite", 272_029_376L,
        "e36aa0b16d4a3ac20c113cd53c96386a7925b20097d089662bb183c760986584"
    ),
    ModelFile(
        "transformer/b19.tflite", 272_029_376L,
        "598523b43e592ec31e85aed1e2de9ba59a94ff36ef4683be31fa9875e4a4c13c"
    ),
    ModelFile(
        "transformer/b20.tflite", 272_029_376L,
        "67ebb79f2848325691c224495aca3dd03379253d5496fce617ed6da5b74e4e61"
    ),
    ModelFile(
        "transformer/b21.tflite", 272_029_376L,
        "fe5f140542081dc6e0098fa528465053447f6b94d6ba10d1ea17ba5e9532250a"
    ),
    ModelFile(
        "transformer/b22.tflite", 272_029_376L,
        "8e4ed0df1ef342d1f6fdd8321b192348e247e54b62a974228a16828fcc9a52cf"
    ),
    ModelFile(
        "transformer/b23.tflite", 272_029_376L,
        "cf5cea4889aacef52f1f3234f142d40108f915b0afc1f3a131214f5a6fbb917e"
    ),
    ModelFile(
        "transformer/b24.tflite", 272_029_376L,
        "0c398d84eb54563cce4ed35c9a7d5065b715a380b9764d3e51d6036d7b37e454"
    ),
    ModelFile(
        "transformer/b25.tflite", 272_029_376L,
        "cb007f8745803fa99b41e206f700bf24609e61e65751c1b6edfca83f44d2d6d4"
    ),
    ModelFile(
        "transformer/b26.tflite", 272_029_376L,
        "1bb21fac878f64db0740752a223fa26c7f00133788fb1ba7053d23922313f6d2"
    ),
    ModelFile(
        "transformer/b27.tflite", 272_029_376L,
        "b6683bd809838f3a01e0aaf472e71b5fef8cc1fd5a32368627926f9a256263d1"
    ),
    ModelFile(
        "transformer/first.tflite", 167_564_160L,
        "1935a0c8d64c7bc464737982dc839a7195dc83c6ff976336dea81d9dc55448ce"
    ),
    ModelFile(
        "transformer/head.tflite", 323_712L,
        "305f8ef745d49f65e444701f497f1261c9206f127830d19768424f116cc63c8b"
    ),
    ModelFile(
        "transformer/text.tflite", 249_298_816L,
        "7ddfca7a4fba4fc26f9c5c0b4a1407f71a9a00551c3bdbb738b2e8c85ed9bdaa"
    ),
    ModelFile(
        "vae/decoder.tflite", 101_208_384L,
        "5c2735d10f0c305b474c8be4e6a11a1d01c338e0f7aede44e69838299dd5b311"
    ),
    ModelFile(
        "vae/encoder.tflite", 77_261_696L,
        "a9e099ce57d04a14dcb405441be328a5a137d60e6b39b08f0bdb21bbc5a34629"
    )
)

internal val qwenImageFiles = qwenEncoders + listOf(
    ModelFile(
        "transformer/b0.tflite", 136_768_000L,
        "890e879682d68892ad8efe7d2aa022d7516817481f1763e30c9785abe3642613"
    ),
    ModelFile(
        "transformer/b1.tflite", 136_768_000L,
        "4d73a308ac6e16da6f74e5d613d41db26e5b473f1c35f49e7e73a505e706b0ce"
    ),
    ModelFile(
        "transformer/b2.tflite", 136_768_000L,
        "d902c1dcec7a012b09ce44db9117bc75e3ddedb34a1a55beccf111685c106064"
    ),
    ModelFile(
        "transformer/b3.tflite", 136_768_000L,
        "f0fa04b6116a3c7a9fed4d62b0e07b426c95113b673e9dc7ef5c50ae86fe20d5"
    ),
    ModelFile(
        "transformer/b4.tflite", 136_768_000L,
        "ec2e3f5cf1854e91b208190e5538544d65966e31e5834ddda0a4bf1cc6029bbc"
    ),
    ModelFile(
        "transformer/b5.tflite", 136_768_000L,
        "0e6b1f11d1ff19d578216b86c3689c965cc8a4c678dce6a5bbf9172f757e6a2c"
    ),
    ModelFile(
        "transformer/b6.tflite", 136_768_000L,
        "7dd751c6f963d7d167b119c4dfa16caf0f7195520ba346bbcc00f23e67ca9bf4"
    ),
    ModelFile(
        "transformer/b7.tflite", 136_768_000L,
        "ab6884cc129cc45184db9571c9b161a7eece96ea8f3f6c89351f383ebea6b5f5"
    ),
    ModelFile(
        "transformer/b8.tflite", 136_768_000L,
        "86cedfeb9a4541f2ee1330cff111b7dde4730f65afbc2e5a1803e0a4aaa6d0ac"
    ),
    ModelFile(
        "transformer/b9.tflite", 136_768_000L,
        "e6039243f35873f919d906eb2acfe0663e00aed181e474f5d69570863c9bc773"
    ),
    ModelFile(
        "transformer/b10.tflite", 136_768_000L,
        "e1d26a4c3ce58fd4545af1c3e27d3ff76211e47327cb57d6b33749e8110a68d4"
    ),
    ModelFile(
        "transformer/b11.tflite", 136_768_000L,
        "761b4583b3ded000435037d68ea645d69f22db12ac50441d4093d4240d976953"
    ),
    ModelFile(
        "transformer/b12.tflite", 136_768_000L,
        "790bf47e5b71336b5b216deeed8de955a7ebbb50bbfab037977efaf8049d0b30"
    ),
    ModelFile(
        "transformer/b13.tflite", 136_768_000L,
        "ea2e7020278502307cc5804f52457083ab4464320adaebb0a68b5f1a8ec67f9d"
    ),
    ModelFile(
        "transformer/b14.tflite", 136_768_000L,
        "76cce36f82e0f4d9fe3aadc1d3599a8fc534b593d8bc1eae687019d8a5d8bf24"
    ),
    ModelFile(
        "transformer/b15.tflite", 136_768_000L,
        "04effb802abfc1f82e89b61f48132b016f56bdcdb367a236b5861a1acc2aaac1"
    ),
    ModelFile(
        "transformer/b16.tflite", 136_768_000L,
        "9de129b5d6d4019ed410ecb10db2376df6f856c15736c90d0236b28e6c63536b"
    ),
    ModelFile(
        "transformer/b17.tflite", 136_768_000L,
        "967206395050a5d3a4644da4dffe0f2b4f745e7c6e319545e13b653801116bfc"
    ),
    ModelFile(
        "transformer/b18.tflite", 136_768_000L,
        "1478d9ee754d7356bbc31e2cd087e575aa6dfee4c71b872e747c2a0b21d37862"
    ),
    ModelFile(
        "transformer/b19.tflite", 136_768_000L,
        "579890a073a1e4c601d427050da1bdaf9fb808480ea2f4eb70547b3ebb43244e"
    ),
    ModelFile(
        "transformer/b20.tflite", 136_768_000L,
        "e4e74c0eb55467355b32ac0c121a1ec9d80246e790e6a54a6acaaac7f2d615b1"
    ),
    ModelFile(
        "transformer/b21.tflite", 136_768_000L,
        "76d6e5dab924c5b93383cacd268498c622d3151fb0ad44e2db22de96782ce02c"
    ),
    ModelFile(
        "transformer/b22.tflite", 136_768_000L,
        "876719f7834b49bb1885fa9d7ee37f7476c939ee3a91bbc658336defffd1f9fd"
    ),
    ModelFile(
        "transformer/b23.tflite", 136_768_000L,
        "eac45d9d8878302c1ba212ba261cf2b454c738e683f47fa7551146c9e65eb549"
    ),
    ModelFile(
        "transformer/b24.tflite", 136_768_000L,
        "282e39d79e5b4a1d375e7b37a22de7e36bf39de8689b27d44089375036c40256"
    ),
    ModelFile(
        "transformer/b25.tflite", 136_768_000L,
        "0a724de1a590561920acc8652f403efee05b4b3ab602f70a0bec38bf0d4ac630"
    ),
    ModelFile(
        "transformer/b26.tflite", 136_768_000L,
        "4c41cdb541e542dba30e0f5c22bd2b2ae0747436af007fefda736026c605f36d"
    ),
    ModelFile(
        "transformer/b27.tflite", 136_768_000L,
        "11f6a32395a2531324d70275ede5613be4579f07a9a48f27f89f2d35f01316d1"
    ),
    ModelFile(
        "transformer/b28.tflite", 136_768_000L,
        "f18f53d508eb0fd74399f7a9bf3013e695cd9c32544c0a0cac33c1df2845ebf0"
    ),
    ModelFile(
        "transformer/b29.tflite", 136_768_000L,
        "6c8ed72a24249af98dc1b07b5bfa59d6d31d8216d96b0565e367f32fdcfe791b"
    ),
    ModelFile(
        "transformer/b30.tflite", 136_768_000L,
        "f2d61563f1514209e533c9e858b5dd41de13783ee9a1bcf25804b622207ecb45"
    ),
    ModelFile(
        "transformer/b31.tflite", 136_768_000L,
        "630298c03e4d94d18d7bb880ee864bda82bbcada212ff4115fee0fa6fff76f85"
    ),
    ModelFile(
        "transformer/head.tflite", 559_872L,
        "c8cc07d21f4607833846d8ceffc7cba72ef3306ec35e56e6cfdad03f64eb886e"
    ),
    ModelFile(
        "transformer/step_embed.tflite", 204_083_648L,
        "aa48252d993521479772765948287a5243093def660e40ec150b13dffa248b5b"
    ),
    ModelFile(
        "transformer/text_proj.tflite", 67_161_344L,
        "912e104ffb8391c3e472cf37f5232283fa52b379f609e4b6c544acfeecc7d37d"
    )
)

internal val qwenImageTurboFiles = qwenEncoders + listOf(
    ModelFile(
        "transformer/b0.tflite", 136_768_000L,
        "a7ac6087a3fb37609fb4109336584c3d083dac6ce035805a767f249dcc5dd0a7"
    ),
    ModelFile(
        "transformer/b1.tflite", 136_768_000L,
        "3695677eb1ebf5c0e8aabb614a7eaf1e07ee1ef99228bc29e5491afb7e2ea965"
    ),
    ModelFile(
        "transformer/b2.tflite", 136_768_000L,
        "706023ed372514d4c05a04aab9fa4f4cb08ca0e5b2620e19e2d4efbab99c2aca"
    ),
    ModelFile(
        "transformer/b3.tflite", 136_768_000L,
        "01afb4735a2a6e802dc5ff554747c88131635d9f3bc6ccd464967ece509dd9d4"
    ),
    ModelFile(
        "transformer/b4.tflite", 136_768_000L,
        "3bf8b35c3421243d3f57c51811a2b4d82f77c6a6b27b1e828609d1fac035ffcb"
    ),
    ModelFile(
        "transformer/b5.tflite", 136_768_000L,
        "1789a5c894d7e6e0d21b77ca957d2f2fc367b20e22afbdd590620271773aaac5"
    ),
    ModelFile(
        "transformer/b6.tflite", 136_768_000L,
        "b899fecfe3f0b76177930eac61eecd439f3f7eab03a093421fc3ecc6c73bb900"
    ),
    ModelFile(
        "transformer/b7.tflite", 136_768_000L,
        "6fc0d29c2b41173e7891a9a3fb0c9386210cd48df2064d9aa7d9020e065a01e3"
    ),
    ModelFile(
        "transformer/b8.tflite", 136_768_000L,
        "06749caa8ad0b7ed6b7f765b3fdc6b129527b49de5e6d1ae012b9475deb0d581"
    ),
    ModelFile(
        "transformer/b9.tflite", 136_768_000L,
        "69512bbd641b55f38e83df1567d428bf8ce7c64d780fbb7e44350dfc120c6d21"
    ),
    ModelFile(
        "transformer/b10.tflite", 136_768_000L,
        "7515fa20a512dc5b5f16d3fcaecac9ff9eccc067852380cf3779ae217ae881be"
    ),
    ModelFile(
        "transformer/b11.tflite", 136_768_000L,
        "12ab92d08525821806277c83571b6de4d63f86fad734bc1494233df16ece57ef"
    ),
    ModelFile(
        "transformer/b12.tflite", 136_768_000L,
        "c1503771f3421f334a422463d10f72f4442b79b33f0dc96e72d2cd8ba3e68dc6"
    ),
    ModelFile(
        "transformer/b13.tflite", 136_768_000L,
        "39cf0dfb4d52e01c46b037b84867786c17d1e6fc904a90568f984dd030e51228"
    ),
    ModelFile(
        "transformer/b14.tflite", 136_768_000L,
        "0bf910e03af2f6c5d510cc6d9f15d029ba1c4b6c74f08606c775f1fbe81bc841"
    ),
    ModelFile(
        "transformer/b15.tflite", 136_768_000L,
        "dbdb59492e12ccf5a5875fd1f268c1f2ad6099961a92d5a3e8d0a7f117c03009"
    ),
    ModelFile(
        "transformer/b16.tflite", 136_768_000L,
        "a7d266e0ee2d39c43aa89e9574762a35be9a16a87adbbe08d1f1a4bb5f8aa40b"
    ),
    ModelFile(
        "transformer/b17.tflite", 136_768_000L,
        "a0456e8aeb90b991b165d3d79b0f272ef15121073d55d3e76e90ea59e0a4730d"
    ),
    ModelFile(
        "transformer/b18.tflite", 136_768_000L,
        "2ef52f5b4b1110858fd23f13278e9491256cd4e59ce645000e31bff699febc00"
    ),
    ModelFile(
        "transformer/b19.tflite", 136_768_000L,
        "252d0d35b4c3721a3d092b5300ca7357d8f7048cae3a44bfa4211ae7cc899cb1"
    ),
    ModelFile(
        "transformer/b20.tflite", 136_768_000L,
        "5e44e1c489dbdf631875fc4bb0375b103ede9f1a8b2224c82c04050938bacfad"
    ),
    ModelFile(
        "transformer/b21.tflite", 136_768_000L,
        "6db0cff5d0af7d948b3b1082b0a657b952bfb042079129af301117833c8a5772"
    ),
    ModelFile(
        "transformer/b22.tflite", 136_768_000L,
        "473906ebada05e222ee91124c9cfcf403042d51f07e96ffcd6716e2ff9def2f4"
    ),
    ModelFile(
        "transformer/b23.tflite", 136_768_000L,
        "19b20c6973660a46f74feb9fce31e12a2c643dc754020a0e8d20c8e5fa78f901"
    ),
    ModelFile(
        "transformer/b24.tflite", 136_768_000L,
        "9c3e00ac31dcdcee65e6e395b9342f031ce1796119c01834c9aa0ddc7c66cd3e"
    ),
    ModelFile(
        "transformer/b25.tflite", 136_768_000L,
        "9f319b2f335263302fe683fa3c579525078edc66af87797cba8f4ca6eca26106"
    ),
    ModelFile(
        "transformer/b26.tflite", 136_768_000L,
        "fd171d16410cd637f1ff4bf73208bbd393f0150585c8d0fee700ee3ff6d970eb"
    ),
    ModelFile(
        "transformer/b27.tflite", 136_768_000L,
        "b935c198f10d0e8912d080b2dc322d9eef763729440a1f701671f4db6528ab54"
    ),
    ModelFile(
        "transformer/b28.tflite", 136_768_000L,
        "03f4a26718e7b5ecf3233963df1ffcb93105edd6367fb53011b1ccaa5a403f39"
    ),
    ModelFile(
        "transformer/b29.tflite", 136_768_000L,
        "257e54f4f914ca501e87bcd3d8f352ec25dae5cc7ca75649473a3ef1942b1fd9"
    ),
    ModelFile(
        "transformer/b30.tflite", 136_768_000L,
        "74ee76d44226a1aca0506a2502765e7c8fedac55feeeb3cd17030d7bcbdcc229"
    ),
    ModelFile(
        "transformer/b31.tflite", 136_768_000L,
        "e7a13da58c0410aac30cb39f5cf4d19329cb9356c0003af6381d6e1084fd868d"
    ),
    ModelFile(
        "transformer/head.tflite", 559_872L,
        "8b4d4eb4c7c790515359a097f4aa8c0c947dc41ae86a438f3cadaf43aaed0b10"
    ),
    ModelFile(
        "transformer/step_embed.tflite", 204_083_648L,
        "0c5a0ddc91a1f11d637077c91b52e03fccb8bebe991e7951c14cde7e17c9974e"
    ),
    ModelFile(
        "transformer/text_proj.tflite", 67_161_344L,
        "3f751a03d3dd98339dfbfe838f0a2aada6cddb368b1f1778c01355bcc20c5805"
    )
)