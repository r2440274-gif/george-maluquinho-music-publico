# George Maluquinho Music

Aplicativo Android nativo para guardar cópias de músicas escolhidas pelo usuário e ouvi-las offline. O app não apaga os arquivos originais e não usa rede, permissões de armazenamento ou bibliotecas externas.

## APK de teste

[Baixar George-Maluquinho-Music-debug.apk](https://github.com/r2440274-gif/george-maluquinho-music-publico/releases/download/v1.0.0/George-Maluquinho-Music-debug.apk)

Este APK é uma compilação de depuração/teste, não uma versão da Play Store. O Android pode exibir um aviso ao instalar APKs baixados fora da Play Store.

## Compilar

Requer JDK e Android SDK platform 35/build-tools 35.0.0. Execute `./build.sh`. O script gera um APK de depuração assinado para teste.

As cópias importadas ficam no armazenamento privado do app e são removidas ao desinstalá-lo; não há backup em nuvem. Teste cada cópia antes de excluir qualquer original.
