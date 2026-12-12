## caso 1: sale 0
Il padre di destinazione ha lo stesso livello (ma diverso codice)

             06.     
        +      06.01   padre 1
        |      06.02   padre Secondo
        |
        +->  07.     
                07.01   padre 2
stesso livello, codice esiste gia ! (x.01)
## Caso 2: salgo di livello

             06.     
        +      06.01   padre 1
        |      06.02   padre Secondo
        |
        |    07.     
        |      07.01   padre 2
        +--->    07.01.01 "padre 1"


scende
        07.02   + 07.02.01
   <-   13.     + 13.01

# Versione con Eugenia

 Nuova situazione con spostaNodo(CodStat nodoDa, CodStat nodoA)
     00                    Radice
       01                    Nodo - 01
         01.02                 Nodo - 01.02
           01.02.03              Nodo - 01.02.03
             01.02.03.04           Nodo - 01.02.03.04
         01.03                 Nodo - 01.03
           01.03.03              *no nodo*
             01.03.03.05           Nodo - 01.03.03.05
             01.03.03.06           Nodo - 01.03.03.06
           01.03.04              Nodo - 01.03.04
             01.03.04.05           Nodo - 01.03.04.05
             01.03.04.06           Nodo - 01.03.04.06

01.02.03 --> 01.03 (stesso livello)

     00                    Radice
       01                    Nodo - 01
         01.02                 Nodo - 01.02
           01.02.03              Nodo - 01.02.03
             01.02.03.04           Nodo - 01.02.03.04
         01.03                 Nodo - 01.03
   no      01.03.03              Nodo - 01.02.03
   no        01.03.03.04          Nodo - 01.02.03.04
   ok   01.03.05              Nodo - 01.02.03
   ok     01.03.05.04           Nodo - 01.02.03.04

01.02.03 --> 02 (calando di 1 livello)

     00                    Radice
       ...
       02                     *nod nodo* - 02
         02.03              Nodo - 01.02.03
           02.03.04           Nodo - 01.02.03.04

01.02.03 --> 01.03.04 (salendo di 1 livello)

     00                    Radice
       01                    Nodo - 01
         01.02                 Nodo - 01.02
           01.02.03              Nodo - 01.02.03
             01.02.03.04           Nodo - 01.02.03.04
         01.03                 Nodo - 01.03
           01.03.03              *no nodo*
             01.03.03.05           Nodo - 01.03.03.05
             01.03.03.06           Nodo - 01.03.03.06
           01.03.04              Nodo - 01.03.04
             01.03.04.01              Nodo - 01.02.03  
                01.03.04.01.01           Nodo - 01.02.03.04

# Versione Ri-pensata

 Situazione di partenza
     00                    Radice
       01                    Nodo - 01
         01.02                 Nodo - 01.02
           01.02.03              Nodo - 01.02.03
             01.02.03.04           Nodo - 01.02.03.04
         01.03                 Nodo - 01.03
           01.03.03              *no nodo*
             01.03.03.05           Nodo - 01.03.03.05
             01.03.03.06           Nodo - 01.03.03.06
           01.03.04              Nodo - 01.03.04
             01.03.04.05           Nodo - 01.03.04.05
             01.03.04.06           Nodo - 01.03.04.06

01.02.03 --> 01.03.04 (stesso livello)
     01.03.04
     aa.bb.cc
       01.03.04.03 
       mm.nn.oo.cc
     00                    Radice
       01                    Nodo - 01
         01.02                 Nodo - 01.02
           01.02.03              Nodo - 01.02.03
             01.02.03.04           Nodo - 01.02.03.04
         01.03                 Nodo - 01.03
           01.03.03              Nodo - 01.02.03
             01.03.03.04          Nodo - 01.02.03.04
           01.03.04            Nodo - 01.03.04
           ========
             01.03.04.03                             <--- nodo Da
             ========.CC


01.02.03 --> 02 (calando di 1 livello)

     00                    Radice
       ...
       02                     *nod nodo* - 02
         02.03              Nodo - 01.02.03
           02.03.04           Nodo - 01.02.03.04

01.02.03 --> 01.03.04 (salendo di 1 livello)

     00                    Radice
       01                    Nodo - 01
         01.02                 Nodo - 01.02
           01.02.03              Nodo - 01.02.03
             01.02.03.04           Nodo - 01.02.03.04
         01.03                 Nodo - 01.03
           01.03.03              *no nodo*
             01.03.03.05           Nodo - 01.03.03.05
             01.03.03.06           Nodo - 01.03.03.06
           01.03.04              Nodo - 01.03.04
             01.03.04.01              Nodo - 01.02.03  
                01.03.04.01.01           Nodo - 01.02.03.04
