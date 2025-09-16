package jet_perf

import scala.util.Random

object ScenarioUtil {

  def selectFields(attributes: List[String]):List[String] = _selectFields(attributes);

  private def _selectFields(attributes: List[String]): List[String] = {

    val selectedFields:List[String] = attributes.foldLeft(List[String]())( (acc: List[String], attribute: String) => {
      val include: Boolean = Random.nextBoolean();

      include match {
        case true => attribute::acc
        case false => acc
      }
    })

    if(selectedFields.isEmpty){
      attributes.slice(0, 1)
    } else {
      selectedFields
    }
  }
}
